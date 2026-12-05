
package com.diagnosticlab.iam.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.domain.OrganizationMembership;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.repository.EmailVerificationTokenRepository;
import com.diagnosticlab.iam.repository.OrganizationMembershipRepository;
import com.diagnosticlab.iam.repository.PasswordResetTokenRepository;
import com.diagnosticlab.iam.repository.RefreshTokenRepository;
import com.diagnosticlab.iam.repository.UserRepository;

@Service
public class UnverifiedSignupCleanupService {

    private static final Logger log =
            LoggerFactory.getLogger(UnverifiedSignupCleanupService.class);

    private static final int BATCH_SIZE = 100;
    private static final int SIGNUP_EXPIRY_HOURS = 24;

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final OrganizationMembershipRepository membershipRepository;

    public UnverifiedSignupCleanupService(
            UserRepository userRepository,
            EmailVerificationTokenRepository emailVerificationTokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            OrganizationMembershipRepository membershipRepository) {

        this.userRepository = userRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.membershipRepository = membershipRepository;
    }

    @Scheduled(cron = "0 30 2 * * *")
    @Transactional
    public void cleanupExpiredSignups() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.minusHours(SIGNUP_EXPIRY_HOURS);

        List<User> candidates =
                userRepository.findByEmailVerifiedFalseAndStatusAndCreatedAtBefore(
                        "ACTIVE",
                        cutoff,
                        PageRequest.of(0, BATCH_SIZE));

        int expiredCount = 0;

        for (User candidate : candidates) {

            Optional<User> lockedUser =
                    userRepository.findByIdForUpdate(candidate.getId());

            if (lockedUser.isEmpty()) {
                continue;
            }

            User user = lockedUser.get();

            // Recheck eligibility after acquiring the lock.
            if (user.isEmailVerified()
                    || !"ACTIVE".equals(user.getStatus())
                    || user.getCreatedAt() == null
                    || !user.getCreatedAt().isBefore(cutoff)) {
                continue;
            }

            Long userId = user.getId();

            // Preserve the original email before freeing the unique email.
            if (user.getExpiredEmail() == null) {
                user.setExpiredEmail(user.getEmail());
            }

            user.setEmail("expired+" + userId + "@invalid.invalid");
            user.setStatus("EXPIRED");
            user.setTokenVersion(user.getTokenVersion() + 1);

            userRepository.save(user);

            // Invalidate all outstanding email verification OTPs.
            emailVerificationTokenRepository.invalidateAllActiveTokens(
                    userId, now);

            // Revoke active refresh tokens.
            refreshTokenRepository.revokeAllActiveByUserId(userId, now);

            // Revoke outstanding password-reset tokens.
            passwordResetTokenRepository.revokeAllActiveTokens(userId, now);

            // Expire all organization memberships for this user.
            List<OrganizationMembership> memberships =
                    membershipRepository.findByUserId(userId);

            for (OrganizationMembership membership : memberships) {
                membership.setStatus("EXPIRED");
            }

            if (!memberships.isEmpty()) {
                membershipRepository.saveAll(memberships);
            }

            expiredCount++;
        }

        if (expiredCount > 0) {
            log.info("Expired {} unverified signup(s).", expiredCount);
        }
    }
}

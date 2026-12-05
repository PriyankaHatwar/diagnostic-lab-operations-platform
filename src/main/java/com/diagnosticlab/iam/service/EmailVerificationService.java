

package com.diagnosticlab.iam.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.iam.domain.EmailVerificationToken;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.EmailVerificationResult;
import com.diagnosticlab.iam.dto.ResendOtpResponse;
import com.diagnosticlab.iam.repository.EmailVerificationTokenRepository;
import com.diagnosticlab.iam.repository.UserRepository;

@Service
public class EmailVerificationService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int MAX_OTP_REQUESTS_PER_HOUR = 3;
    private static final int OTP_COOLDOWN_SECONDS = 60;
    private static final int OTP_VALIDITY_MINUTES = 5;

    private static final String RESEND_MESSAGE =
            "If the email address is registered and requires verification, "
                    + "a new OTP will be sent when eligible.";

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final OtpHashService otpHashService;
    private final OtpGenerator otpGenerator;
    private final EmailService emailService;

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationTokenRepository tokenRepository,
            OtpHashService otpHashService,
            OtpGenerator otpGenerator,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.otpHashService = otpHashService;
        this.otpGenerator = otpGenerator;
        this.emailService = emailService;
    }

    @Transactional
    public EmailVerificationResult verifyEmail(String email, String otp) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        // Lock user first to serialize verification and resend operations.
        User user = userRepository.findByEmailForUpdate(normalizedEmail)
                .orElse(null);

        if (user == null) {
            return new EmailVerificationResult(
                    false, "Invalid email or OTP.");
        }

        if (user.isEmailVerified()) {
            return new EmailVerificationResult(
                    true, "Email is already verified.");
        }

        List<EmailVerificationToken> tokens =
                tokenRepository.findActiveTokensForUpdate(user.getId());

        if (tokens.isEmpty()) {
            return new EmailVerificationResult(
                    false, "No active OTP found. Please request a new OTP.");
        }

        // Latest active OTP
        EmailVerificationToken token = tokens.get(0);

        LocalDateTime now = LocalDateTime.now();

        if (token.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            token.setConsumedAt(now);
            tokenRepository.save(token);

            return new EmailVerificationResult(
                    false,
                    "Maximum OTP attempts reached. Please request a new OTP.");
        }

        if (!token.getExpiresAt().isAfter(now)) {
            token.setConsumedAt(now);
            tokenRepository.save(token);

            return new EmailVerificationResult(
                    false, "OTP has expired. Please request a new OTP.");
        }

        String submittedHash = otpHashService.hashOtp(otp);

        boolean otpMatches = MessageDigest.isEqual(
                token.getOtpHash().getBytes(StandardCharsets.UTF_8),
                submittedHash.getBytes(StandardCharsets.UTF_8));

        if (!otpMatches) {

            int failedAttempts = token.getFailedAttempts() + 1;
            token.setFailedAttempts(failedAttempts);

            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                token.setConsumedAt(now);
            }

            tokenRepository.save(token);

            return new EmailVerificationResult(
                    false,
                    failedAttempts >= MAX_FAILED_ATTEMPTS
                            ? "Maximum OTP attempts reached. Please request a new OTP."
                            : "Invalid OTP. Attempts remaining: "
                                    + (MAX_FAILED_ATTEMPTS - failedAttempts));
        }

        // OTP is correct: consume it and verify the user.
        token.setConsumedAt(now);
        tokenRepository.save(token);

        user.setEmailVerified(true);
        user.setEmailVerifiedAt(now);
        userRepository.save(user);

        return new EmailVerificationResult(
                true, "Email verified successfully.");
    }

    @Transactional
    public ResendOtpResponse resendOtp(String email) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        // Lock user before checking cooldown and hourly request count.
        User user = userRepository.findByEmailForUpdate(normalizedEmail)
                .orElse(null);

        // Return the same response to avoid revealing account existence.
        if (user == null || user.isEmailVerified()) {
            return new ResendOtpResponse(RESEND_MESSAGE);
        }

        LocalDateTime now = LocalDateTime.now();

        // Check the latest OTP request for cooldown.
        var latestToken = tokenRepository
                .findTopByUserIdOrderByCreatedAtDesc(user.getId());

        if (latestToken.isPresent()) {

            LocalDateTime lastRequestTime =
                    latestToken.get().getCreatedAt();

            if (lastRequestTime != null
                    && lastRequestTime.plusSeconds(OTP_COOLDOWN_SECONDS)
                            .isAfter(now)) {

                return new ResendOtpResponse(RESEND_MESSAGE);
            }
        }

        // Count all OTP requests, including signup OTP,
        // within the rolling one-hour window.
        long requestCount = tokenRepository
                .countByUserIdAndCreatedAtAfter(
                        user.getId(), now.minusHours(1));

        if (requestCount >= MAX_OTP_REQUESTS_PER_HOUR) {
            return new ResendOtpResponse(RESEND_MESSAGE);
        }

        // Invalidate all previously active OTPs.
        List<EmailVerificationToken> activeTokens =
                tokenRepository.findActiveTokensForUpdate(user.getId());

        for (EmailVerificationToken oldToken : activeTokens) {
            oldToken.setConsumedAt(now);
        }

        tokenRepository.saveAll(activeTokens);

        // Generate a new secure OTP.
        String otp = otpGenerator.generateOtp();

        EmailVerificationToken newToken =
                new EmailVerificationToken();

        newToken.setUserId(user.getId());
        newToken.setOtpHash(otpHashService.hashOtp(otp));
        newToken.setExpiresAt(now.plusMinutes(OTP_VALIDITY_MINUTES));
        newToken.setFailedAttempts(0);

        tokenRepository.saveAndFlush(newToken);

        // Send the new OTP to the registered email.
        try {
            emailService.sendVerificationOtp(user.getEmail(), otp);
        } catch (MailException exception) {

            // Do not leave an undelivered OTP active.
            newToken.setConsumedAt(LocalDateTime.now());
            tokenRepository.save(newToken);

            return new ResendOtpResponse(RESEND_MESSAGE);
        }

        return new ResendOtpResponse(RESEND_MESSAGE);
    }
}


package com.diagnosticlab.iam.service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.DuplicateEmailException;
import com.diagnosticlab.iam.domain.*;
import com.diagnosticlab.iam.dto.SignupRequest;
import com.diagnosticlab.iam.dto.SignupResponse;
import com.diagnosticlab.iam.repository.*;

@Service
public class SignupService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final RoleRepository roleRepository;
    private final MembershipRoleRepository membershipRoleRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpGenerator otpGenerator;
    private final OtpHashService otpHashService;
    private final EmailService emailService;

    public SignupService(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            OrganizationMembershipRepository membershipRepository,
            RoleRepository roleRepository,
            MembershipRoleRepository membershipRoleRepository,
            EmailVerificationTokenRepository emailVerificationTokenRepository,
            PasswordEncoder passwordEncoder,
            OtpGenerator otpGenerator,
            OtpHashService otpHashService,
            EmailService emailService) {

        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.roleRepository = roleRepository;
        this.membershipRoleRepository = membershipRoleRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpGenerator = otpGenerator;
        this.otpHashService = otpHashService;
        this.emailService = emailService;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(
                    "An account with this email already exists.");
        }

        Role adminRole = roleRepository.findByName("ORGANIZATION_ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "ORGANIZATION_ADMIN role is not configured."));

        Organization organization = new Organization();
        organization.setName(request.getOrganizationName().trim());
        organization.setCode(generateOrganizationCode());
        organization.setEmail(email);
        organization.setStatus("ACTIVE");

        organization = organizationRepository.save(organization);

        User user = new User();
        user.setFullName(request.getAdminName().trim());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword()));
        user.setStatus("ACTIVE");
        user.setEmailVerified(false);

        user = userRepository.save(user);

        OrganizationMembership membership =
                new OrganizationMembership();

        membership.setOrganizationId(organization.getId());
        membership.setUserId(user.getId());
        membership.setStatus("ACTIVE");

        membership = membershipRepository.save(membership);

        MembershipRole membershipRole = new MembershipRole();
        membershipRole.setMembershipId(membership.getId());
        membershipRole.setRoleId(adminRole.getId());

        membershipRoleRepository.save(membershipRole);

        // Generate secure 6-digit OTP
        String otp = otpGenerator.generateOtp();

        // Store only HMAC-SHA256 hash
        EmailVerificationToken verificationToken =
                new EmailVerificationToken();

        verificationToken.setUserId(user.getId());
        verificationToken.setOtpHash(otpHashService.hashOtp(otp));
        verificationToken.setExpiresAt(
                LocalDateTime.now().plusMinutes(5));
        verificationToken.setFailedAttempts(0);

        emailVerificationTokenRepository.save(verificationToken);

        // Send OTP to registered email
        emailService.sendVerificationOtp(email, otp);

        return new SignupResponse(
                "Organization registered. Please verify your email using the OTP sent to your email address.",
                organization.getId());
    }

    private String generateOrganizationCode() {
        return "ORG-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase(Locale.ROOT);
    }
}


package com.diagnosticlab.iam.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.InvalidCredentialsException;
import com.diagnosticlab.iam.domain.User;
import com.diagnosticlab.iam.dto.LoginRequest;
import com.diagnosticlab.iam.dto.LoginResponse;
import com.diagnosticlab.iam.repository.UserRepository;

@Service
public class LoginService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttemptService;

    public LoginService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            LoginAttemptService loginAttemptService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        // Check whether this email has reached the failed-attempt limit.
        if (loginAttemptService.isLocked(email)) {
            throw new InvalidCredentialsException(
                    "Invalid email or password.");
        }

        User user = userRepository.findByEmail(email).orElse(null);

        // Record failure when the email does not exist.
        if (user == null) {
            loginAttemptService.recordAttempt(
                    null, email, ipAddress, false);

            throw new InvalidCredentialsException(
                    "Invalid email or password.");
        }

        // Reject inactive users and record the failed attempt.
        if (!"ACTIVE".equals(user.getStatus())) {
            loginAttemptService.recordAttempt(
                    user.getId(), email, ipAddress, false);

            throw new InvalidCredentialsException(
                    "Invalid email or password.");
        }

        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(), user.getPasswordHash());

        // Record incorrect passwords.
        if (!passwordMatches) {
            loginAttemptService.recordAttempt(
                    user.getId(), email, ipAddress, false);

            throw new InvalidCredentialsException(
                    "Invalid email or password.");
        }

        // Block login until the email address is verified.
        if (!user.isEmailVerified()) {
            throw new InvalidCredentialsException(
                    "Please verify your email before logging in.");
        }

        // Generate access token with the current token version.
        String accessToken = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getTokenVersion());

        String refreshToken = refreshTokenService.createRefreshToken(
                user.getId());

        // Record successful login.
        loginAttemptService.recordAttempt(
                user.getId(), email, ipAddress, true);

        return new LoginResponse(
                "Login successful.",
                accessToken,
                refreshToken,
                "Bearer",
                900);
    }
}

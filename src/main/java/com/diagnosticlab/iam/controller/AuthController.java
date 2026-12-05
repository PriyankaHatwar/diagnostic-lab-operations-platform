
package com.diagnosticlab.iam.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.diagnosticlab.iam.dto.EmailVerificationResult;
import com.diagnosticlab.iam.dto.ForgotPasswordRequest;
import com.diagnosticlab.iam.dto.LoginRequest;
import com.diagnosticlab.iam.dto.LoginResponse;
import com.diagnosticlab.iam.dto.PasswordResetResponse;
import com.diagnosticlab.iam.dto.RefreshRequest;
import com.diagnosticlab.iam.dto.RefreshResponse;
import com.diagnosticlab.iam.dto.ResendOtpRequest;
import com.diagnosticlab.iam.dto.ResendOtpResponse;
import com.diagnosticlab.iam.dto.ResetPasswordRequest;
import com.diagnosticlab.iam.dto.SignupRequest;
import com.diagnosticlab.iam.dto.SignupResponse;
import com.diagnosticlab.iam.dto.VerifyEmailRequest;
import com.diagnosticlab.iam.service.EmailVerificationService;
import com.diagnosticlab.iam.service.LoginService;
import com.diagnosticlab.iam.service.PasswordResetService;
import com.diagnosticlab.iam.service.RefreshTokenService;
import com.diagnosticlab.iam.service.SignupService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final SignupService signupService;
    private final LoginService loginService;
    private final RefreshTokenService refreshTokenService;
    private final EmailVerificationService emailVerificationService;
    private final PasswordResetService passwordResetService;

    public AuthController(
            SignupService signupService,
            LoginService loginService,
            RefreshTokenService refreshTokenService,
            EmailVerificationService emailVerificationService,
            PasswordResetService passwordResetService) {

        this.signupService = signupService;
        this.loginService = loginService;
        this.refreshTokenService = refreshTokenService;
        this.emailVerificationService = emailVerificationService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(
            @Valid @RequestBody SignupRequest request) {

        SignupResponse response = signupService.signup(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress = httpRequest.getRemoteAddr();

        LoginResponse response = loginService.login(request, ipAddress);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> refresh(
            @Valid @RequestBody RefreshRequest request) {

        RefreshResponse response = refreshTokenService.refreshAccessToken(
                request.getRefreshToken());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody RefreshRequest request) {

        refreshTokenService.revokeRefreshToken(request.getRefreshToken());

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verify-email")
    public ResponseEntity<EmailVerificationResult> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request) {

        EmailVerificationResult result =
                emailVerificationService.verifyEmail(
                        request.getEmail(),
                        request.getOtp());

        if (result.isSuccess()) {
            return ResponseEntity.ok(result);
        }

        return ResponseEntity.badRequest().body(result);
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ResendOtpResponse> resendOtp(
            @Valid @RequestBody ResendOtpRequest request) {

        ResendOtpResponse response =
                emailVerificationService.resendOtp(request.getEmail());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<PasswordResetResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        PasswordResetResponse response =
                passwordResetService.forgotPassword(request.getEmail());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<PasswordResetResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        PasswordResetResponse response =
                passwordResetService.resetPassword(
                        request.getToken(),
                        request.getNewPassword());

        return ResponseEntity.ok(response);
    }
}

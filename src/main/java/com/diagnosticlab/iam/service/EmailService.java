
package com.diagnosticlab.iam.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendVerificationOtp(String recipientEmail, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Diagnostic Lab - Email Verification OTP");

        message.setText(
            "Hello,\n\n" +
            "Your email verification OTP is: " + otp + "\n\n" +
            "This OTP is valid for 5 minutes.\n" +
            "Do not share this OTP with anyone.\n\n" +
            "If you did not request this verification, please ignore this email.\n\n" +
            "Regards,\nDiagnostic Lab Operations Platform"
        );

        mailSender.send(message);
    }

    public void sendPasswordResetToken(String recipientEmail, String resetToken) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Diagnostic Lab - Password Reset Request");

        message.setText(
            "Hello,\n\n" +
            "We received a request to reset your Diagnostic Lab account password.\n\n" +
            "Your password reset token is:\n" +
            resetToken + "\n\n" +
            "This token is valid for 15 minutes and can be used only once.\n" +
            "Do not share this token with anyone.\n\n" +
            "If you did not request a password reset, please ignore this email. " +
            "Your existing password will remain unchanged.\n\n" +
            "Regards,\nDiagnostic Lab Operations Platform"
        );

        mailSender.send(message);
    }

    public void sendNotificationEmail(
            String recipientEmail,
            String subject,
            String emailBody) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject(subject);
        message.setText(emailBody);

        mailSender.send(message);
    }
}

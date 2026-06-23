package com.awsflashcards.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:noreply@awsflashcards.dev}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendPasswordResetEmail(String toEmail, String displayName, String resetUrl) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject("AWS Flash Cards — Reset your password");
        message.setText("""
                Hi %s,

                We received a request to reset your password. Click the link below to choose a new one:

                %s

                This link expires in 30 minutes and can only be used once.
                If you did not request a password reset, you can safely ignore this email.

                — AWS Flash Cards
                """.formatted(displayName, resetUrl));
        mailSender.send(message);
    }
}

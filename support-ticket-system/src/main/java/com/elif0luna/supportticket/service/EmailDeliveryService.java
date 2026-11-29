package com.elif0luna.supportticket.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.exception.EmailDeliveryException;

@Service
public class EmailDeliveryService {
    private static final Logger logger = LoggerFactory.getLogger(EmailDeliveryService.class);
    private final JavaMailSender mailSender;
    private final String sender;
    private final String frontendUrl;

    public EmailDeliveryService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String sender,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.sender = sender;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public void sendPasswordReset(User user, String token) {
        send(user, "Reset your support desk password",
                "Use this link within 15 minutes to reset your password:\n"
                        + frontendUrl + "/reset-password?token=" + token
                        + "\n\nIf you did not request this, you can ignore this email.");
    }

    public void sendEmailVerification(User user, String token) {
        send(user, "Verify your support desk email",
                "Verify your email address within 24 hours:\n"
                        + frontendUrl + "/verify-email?token=" + token
                        + "\n\nIf you did not expect this message, contact your workspace administrator.");
    }

    public void sendUserInvitation(String email, String firstName, String token) {
        send(email, "You are invited to Kindred Support Desk",
                "Hello " + firstName + ",\n\n"
                        + "An administrator invited you to join the support desk. "
                        + "Use this link within 48 hours to set your password and create your account:\n"
                        + frontendUrl + "/register?token=" + token
                        + "\n\nIf you did not expect this invitation, contact your workspace administrator.");
    }

    private void send(User user, String subject, String body) {
        send(user.getEmail(), subject, body);
    }

    private void send(String recipient, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            logger.error("AUTH_EMAIL_DELIVERY_FAILED");
            throw new EmailDeliveryException();
        }
    }
}

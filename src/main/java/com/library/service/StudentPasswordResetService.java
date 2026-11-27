package com.library.service;

import com.library.dao.StudentAccountRepository;
import com.library.model.StudentAccount;
import jakarta.mail.internet.InternetAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class StudentPasswordResetService {
    private static final Logger LOGGER = LoggerFactory.getLogger(StudentPasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StudentAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String baseUrl;
    private final String mailHost;
    private final String fromAddress;

    public StudentPasswordResetService(StudentAccountRepository repository, PasswordEncoder passwordEncoder,
                                       ObjectProvider<JavaMailSender> mailSenders,
                                       @Value("${app.base-url:http://localhost:8080}") String baseUrl,
                                       @Value("${MAIL_HOST:}") String mailHost,
                                       @Value("${MAIL_FROM:}") String fromAddress) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.mailSenders = mailSenders;
        this.baseUrl = baseUrl;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    @Transactional
    public void requestReset(String email) {
        if (email == null || email.isBlank()) return;
        StudentAccount account = repository.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (account == null) return;
        JavaMailSender sender = mailSenders.getIfAvailable();
        if (sender == null || mailHost.isBlank() || fromAddress.isBlank()) {
            LOGGER.warn("Student password reset email is not configured; no reset token was issued.");
            return;
        }
        byte[] randomToken = new byte[32];
        RANDOM.nextBytes(randomToken);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);
        account.setResetToken(sha256(token), LocalDateTime.now().plusMinutes(30));
        repository.save(account);
        try {
            InternetAddress.parse(fromAddress, true);
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(account.getEmail());
            message.setSubject("Library Desk password reset");
            message.setText("Use this one-time link within 30 minutes to reset your password:\n\n"
                    + baseUrl.replaceAll("/$", "") + "/student-reset.html?token=" + token
                    + "\n\nIf you did not request this, ignore this email.");
            sender.send(message);
        } catch (Exception exception) {
            account.clearResetToken();
            repository.save(account);
            LOGGER.warn("Unable to send student password reset email.");
        }
    }

    @Transactional
    public void resetPassword(String token, String newPassword, String confirmation) {
        if (token == null || token.isBlank()) throw new IllegalArgumentException("Reset token is invalid or expired.");
        if (newPassword == null || !newPassword.equals(confirmation)) throw new IllegalArgumentException("Passwords do not match.");
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) throw new IllegalArgumentException("Password must be at most 72 UTF-8 bytes.");
        StudentAccount account = repository.findByResetTokenHash(sha256(token)).orElse(null);
        if (account == null || account.getResetTokenExpiresAt() == null || account.getResetTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Reset token is invalid or expired.");
        }
        account.setPasswordHash(passwordEncoder.encode(newPassword));
        account.clearResetToken();
        repository.save(account);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}

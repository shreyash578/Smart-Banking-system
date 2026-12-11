package com.northstar.banking.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.net.URLEncoder;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.PasswordResetToken;
import com.northstar.banking.repository.PasswordResetTokenRepository;
import com.northstar.banking.repository.UserRepository;

@Service
public class PasswordResetService {
    private static final Logger logger = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom secureRandom = new SecureRandom();
    private static final String INVALID_RESET_MESSAGE = "Reset link is invalid or expired";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final String fromAddress;
    private final long expirationMinutes;

    public PasswordResetService(
        UserRepository userRepository,
        PasswordResetTokenRepository tokenRepository,
        PasswordEncoder passwordEncoder,
        JavaMailSender mailSender,
        @Value("${banking.password-reset.frontend-url}") String frontendUrl,
        @Value("${banking.password-reset.from}") String fromAddress,
        @Value("${banking.password-reset.expiration-minutes}") long expirationMinutes
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.fromAddress = fromAddress;
        this.expirationMinutes = expirationMinutes;
    }

    @Transactional
    public void requestReset(String email) {
        userRepository.findByEmail(email.trim().toLowerCase()).ifPresent(user -> {
            String token = generateToken();
            Instant now = Instant.now();
            PasswordResetToken resetToken = tokenRepository.save(new PasswordResetToken(
                user, hashToken(token), now.plus(expirationMinutes, ChronoUnit.MINUTES)));

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(user.getEmail());
            message.setSubject("Reset your Northstar Bank password");
            message.setText("Use this one-time link to reset your password:\n\n"
                + frontendUrl + "/?email=" + encode(user.getEmail()) + "&token=" + encode(token)
                + "\n\nThis link expires in " + expirationMinutes + " minutes. If you did not request it, ignore this email.");

            try {
                mailSender.send(message);
            } catch (MailException exception) {
                resetToken.consume(Instant.now());
                logger.warn("Password reset email could not be delivered");
            }
        });
    }

    @Transactional
    public void resetPassword(String email, String token, String newPassword) {
        Instant now = Instant.now();
        PasswordResetToken resetToken = tokenRepository.findForUpdateByTokenHash(hashToken(token))
            .filter(candidate -> candidate.isUsableAt(now)
                && candidate.getUser().getEmail().equalsIgnoreCase(email.trim()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_RESET_MESSAGE));

        AppUser user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        tokenRepository.findAllByUserIdAndConsumedAtIsNull(user.getId())
            .forEach(candidate -> candidate.consume(now));
    }

    static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
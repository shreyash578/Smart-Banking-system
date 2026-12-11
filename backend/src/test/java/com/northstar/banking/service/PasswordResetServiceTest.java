package com.northstar.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.PasswordResetToken;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.PasswordResetTokenRepository;
import com.northstar.banking.repository.UserRepository;

class PasswordResetServiceTest {
    private UserRepository users;
    private PasswordResetTokenRepository tokens;
    private PasswordEncoder passwords;
    private JavaMailSender mailSender;
    private PasswordResetService service;
    private AppUser user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokens = mock(PasswordResetTokenRepository.class);
        passwords = mock(PasswordEncoder.class);
        mailSender = mock(JavaMailSender.class);
        user = new AppUser("Alex Morgan", "alex@example.com", "old-hash", Role.CUSTOMER);
        service = new PasswordResetService(users, tokens, passwords, mailSender,
            "http://localhost:5174", "no-reply@example.test", 20);
    }

    @Test
    void resetEmailContainsTokenWhileDatabaseStoresOnlyItsHash() {
        when(users.findByEmail("alex@example.com")).thenReturn(Optional.of(user));
        when(tokens.save(any(PasswordResetToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.requestReset("alex@example.com");

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(tokenCaptor.capture());
        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        String body = mailCaptor.getValue().getText();
        String rawToken = body.substring(body.indexOf("&token=") + 7).split("\\r?\\n")[0];
        assertTrue(body.contains("http://localhost:5174/?email=alex%40example.com&token="));
        assertNotNull(rawToken);
        assertEquals(PasswordResetService.hashToken(rawToken), tokenCaptor.getValue().getTokenHash());
        assertTrue(tokenCaptor.getValue().getExpiresAt().isAfter(Instant.now()));
    }

    @Test
    void resetUpdatesPasswordAndConsumesTheOneTimeToken() {
        when(users.findByEmail("alex@example.com")).thenReturn(Optional.of(user));
        when(tokens.save(any(PasswordResetToken.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwords.encode("new-secure-password")).thenReturn("new-bcrypt-hash");
        service.requestReset("alex@example.com");

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        String body = mailCaptor.getValue().getText();
        String rawToken = body.substring(body.indexOf("&token=") + 7).split("\\r?\\n")[0];
        PasswordResetToken resetToken = new PasswordResetToken(user, PasswordResetService.hashToken(rawToken),
            Instant.now().plusSeconds(600));
        when(tokens.findForUpdateByTokenHash(PasswordResetService.hashToken(rawToken)))
            .thenReturn(Optional.of(resetToken));
        when(tokens.findAllByUserIdAndConsumedAtIsNull(null)).thenReturn(List.of(resetToken));

        service.resetPassword("alex@example.com", rawToken, "new-secure-password");

        assertEquals("new-bcrypt-hash", user.getPassword());
        assertNotNull(resetToken.getConsumedAt());
    }

    @Test
    void unknownEmailDoesNotSendResetEmail() {
        when(users.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        service.requestReset("unknown@example.com");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        verify(tokens, never()).save(any());
    }
}
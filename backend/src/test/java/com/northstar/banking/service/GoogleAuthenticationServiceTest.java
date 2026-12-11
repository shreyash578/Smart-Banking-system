package com.northstar.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.UserRepository;
import com.northstar.banking.security.JwtService;

class GoogleAuthenticationServiceTest {
    private JwtDecoder decoder;
    private UserRepository users;
    private PasswordEncoder passwords;
    private JwtService jwtService;
    private GoogleAuthenticationService service;

    @BeforeEach
    void setUp() {
        decoder = mock(JwtDecoder.class);
        users = mock(UserRepository.class);
        passwords = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        service = new GoogleAuthenticationService(decoder, users, passwords, jwtService, "client-id");
    }

    @Test
    void verifiedGoogleUserIsProvisionedAndReceivesAnAppToken() {
        Jwt identity = Jwt.withTokenValue("google-id-token")
            .header("alg", "RS256")
            .subject("google-user-123")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(300))
            .claim("email", "alex@example.com")
            .claim("email_verified", true)
            .claim("name", "Alex Morgan")
            .claim("aud", List.of("client-id"))
            .build();
        AppUser createdUser = new AppUser("Alex Morgan", "alex@example.com", "random-hash", Role.CUSTOMER);
        when(decoder.decode("google-id-token")).thenReturn(identity);
        when(users.findByEmail("alex@example.com")).thenReturn(Optional.empty());
        when(passwords.encode(anyString())).thenReturn("random-hash");
        when(users.save(any(AppUser.class))).thenReturn(createdUser);
        when(jwtService.createToken(createdUser)).thenReturn("northstar-app-jwt");

        var response = service.signIn("google-id-token");

        assertEquals("northstar-app-jwt", response.token());
        assertEquals("Bearer", response.tokenType());
        verify(users).save(any(AppUser.class));
    }

    @Test
    void invalidGoogleCredentialIsRejected() {
        when(decoder.decode("bad-token")).thenThrow(new BadJwtException("invalid"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.signIn("bad-token"));

        assertEquals(401, error.getStatusCode().value());
    }
}
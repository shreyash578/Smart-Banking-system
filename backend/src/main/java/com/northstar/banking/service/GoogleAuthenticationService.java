package com.northstar.banking.service;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.northstar.banking.dto.LoginResponse;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.UserRepository;
import com.northstar.banking.security.JwtService;

@Service
public class GoogleAuthenticationService {
    private final JwtDecoder googleIdTokenDecoder;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String googleClientId;

    public GoogleAuthenticationService(
        JwtDecoder googleIdTokenDecoder,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        @Value("${banking.google.client-id}") String googleClientId
    ) {
        this.googleIdTokenDecoder = googleIdTokenDecoder;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.googleClientId = googleClientId;
    }

    @Transactional
    public LoginResponse signIn(String credential) {
        if (googleClientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in is not configured");
        }

        Jwt googleIdentity;
        try {
            googleIdentity = googleIdTokenDecoder.decode(credential);
        } catch (JwtException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google credential is invalid or expired");
        }

        String googleEmail = googleIdentity.getClaimAsString("email");
        if (googleEmail == null || googleEmail.isBlank() || !googleEmail.contains("@")
            || !Boolean.TRUE.equals(googleIdentity.getClaimAsBoolean("email_verified"))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google credential is invalid or expired");
        }
        String email = googleEmail.trim().toLowerCase();
        String displayName = googleIdentity.getClaimAsString("name");
        if (displayName == null || displayName.isBlank()) displayName = email.substring(0, email.indexOf('@'));
        final String name = displayName;

        AppUser user = userRepository.findByEmail(email).orElseGet(() -> userRepository.save(
            new AppUser(name, email, passwordEncoder.encode(UUID.randomUUID().toString()), Role.CUSTOMER)));
        return new LoginResponse(jwtService.createToken(user), "Bearer");
    }
}
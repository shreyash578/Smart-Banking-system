package com.northstar.banking.controller;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.northstar.banking.dto.LoginRequest;
import com.northstar.banking.dto.LoginResponse;
import com.northstar.banking.dto.ForgotPasswordRequest;
import com.northstar.banking.dto.GoogleLoginRequest;
import com.northstar.banking.dto.ResetPasswordRequest;
import com.northstar.banking.dto.UserResponse;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.security.JwtService;
import com.northstar.banking.service.PasswordResetService;
import com.northstar.banking.service.GoogleAuthenticationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final PasswordResetService passwordResetService;
    private final GoogleAuthenticationService googleAuthenticationService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService,
        PasswordResetService passwordResetService, GoogleAuthenticationService googleAuthenticationService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.passwordResetService = passwordResetService;
        this.googleAuthenticationService = googleAuthenticationService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));
        return new LoginResponse(jwtService.createToken((AppUser) authentication.getPrincipal()), "Bearer");
    }

    @PostMapping("/google")
    public LoginResponse googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        return googleAuthenticationService.signIn(request.credential());
    }

    @PostMapping("/password/forgot")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.email());
    }

    @PostMapping("/password/reset")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.email(), request.token(), request.newPassword());
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AppUser user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name());
    }
}
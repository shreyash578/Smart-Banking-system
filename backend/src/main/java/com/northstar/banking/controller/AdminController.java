package com.northstar.banking.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.northstar.banking.dto.AccountResponse;
import com.northstar.banking.dto.CreateAccountRequest;
import com.northstar.banking.dto.CreateCustomerRequest;
import com.northstar.banking.dto.UserResponse;
import com.northstar.banking.service.AdminService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/summary")
    public AdminService.AdminSummary summary() { return adminService.summary(); }

    @GetMapping("/customers")
    public List<UserResponse> customers() { return adminService.customers(); }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        return adminService.createCustomer(request.name(), request.email(), request.password());
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@Valid @RequestBody CreateAccountRequest request) {
        return adminService.createAccount(request.customerEmail(), request.name(), request.type(), request.openingBalance());
    }
}
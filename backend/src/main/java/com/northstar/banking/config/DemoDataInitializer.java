package com.northstar.banking.config;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.northstar.banking.model.AccountType;
import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.BankAccount;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.AccountRepository;
import com.northstar.banking.repository.UserRepository;

@Configuration
public class DemoDataInitializer {
    @Bean
    CommandLineRunner seedDemoData(UserRepository users, AccountRepository accounts, PasswordEncoder encoder,
        @Value("${DEMO_DATA_ENABLED:false}") boolean demoDataEnabled,
        @Value("${INITIAL_ADMIN_EMAIL:}") String initialAdminEmail,
        @Value("${INITIAL_ADMIN_PASSWORD:}") String initialAdminPassword,
        @Value("${INITIAL_ADMIN_REQUIRED:false}") boolean initialAdminRequired) {
        return args -> {
            if (users.count() > 0) return;

            if (!demoDataEnabled) {
                if (initialAdminEmail.isBlank() || initialAdminPassword.isBlank()) {
                    if (initialAdminRequired) {
                        throw new IllegalStateException(
                            "INITIAL_ADMIN_EMAIL and INITIAL_ADMIN_PASSWORD are required for the empty database");
                    }
                    return;
                }

                users.save(new AppUser("Northstar Admin", initialAdminEmail.trim().toLowerCase(),
                    encoder.encode(initialAdminPassword), Role.ADMIN));
                return;
            }

            AppUser admin = users.save(new AppUser("Morgan Admin", "admin@northstar.bank",
                encoder.encode("Admin123!"), Role.ADMIN));
            AppUser alex = users.save(new AppUser("Alex Morgan", "alex@northstar.bank",
                encoder.encode("Customer123!"), Role.CUSTOMER));
            AppUser taylor = users.save(new AppUser("Taylor Reed", "taylor@northstar.bank",
                encoder.encode("Customer123!"), Role.CUSTOMER));

            accounts.save(new BankAccount("1000000001", "Everyday checking", AccountType.CHECKING,
                new BigDecimal("4280.50"), alex));
            accounts.save(new BankAccount("1000000002", "Rainy day savings", AccountType.SAVINGS,
                new BigDecimal("12850.00"), alex));
            accounts.save(new BankAccount("2000000001", "Everyday checking", AccountType.CHECKING,
                new BigDecimal("2760.25"), taylor));
        };
    }
}
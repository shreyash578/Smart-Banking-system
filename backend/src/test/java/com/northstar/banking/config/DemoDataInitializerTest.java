package com.northstar.banking.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.northstar.banking.model.AppUser;
import com.northstar.banking.model.Role;
import com.northstar.banking.repository.AccountRepository;
import com.northstar.banking.repository.UserRepository;

class DemoDataInitializerTest {
    private UserRepository users;
    private AccountRepository accounts;
    private PasswordEncoder encoder;
    private DemoDataInitializer initializer;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        accounts = mock(AccountRepository.class);
        encoder = mock(PasswordEncoder.class);
        initializer = new DemoDataInitializer();
        when(users.count()).thenReturn(0L);
        when(encoder.encode(any())).thenReturn("encoded-password");
    }

    @Test
    void createsOnlyConfiguredAdminWhenDemoDataIsDisabled() throws Exception {
        CommandLineRunner runner = initializer.seedDemoData(users, accounts, encoder, false,
            " Admin@Northstar.bank ", "generated-secret", true);

        runner.run();

        ArgumentCaptor<AppUser> user = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(user.capture());
        assertEquals("admin@northstar.bank", user.getValue().getEmail());
        assertEquals("Northstar Admin", user.getValue().getFullName());
        assertEquals(Role.ADMIN, user.getValue().getRole());
        assertEquals("encoded-password", user.getValue().getPassword());
        verify(accounts, never()).save(any());
    }

    @Test
    void failsStartupWhenRequiredAdminCredentialsAreMissing() {
        CommandLineRunner runner = initializer.seedDemoData(users, accounts, encoder, false,
            "", "", true);

        IllegalStateException error = assertThrows(IllegalStateException.class, runner::run);

        assertEquals("INITIAL_ADMIN_EMAIL and INITIAL_ADMIN_PASSWORD are required for the empty database",
            error.getMessage());
        verify(users, never()).save(any());
    }

    @Test
    void keepsDemoSeedForLocalCompose() throws Exception {
        CommandLineRunner runner = initializer.seedDemoData(users, accounts, encoder, true,
            "", "", false);

        runner.run();

        verify(users, org.mockito.Mockito.times(3)).save(any(AppUser.class));
        verify(accounts, org.mockito.Mockito.times(3)).save(any());
    }
}

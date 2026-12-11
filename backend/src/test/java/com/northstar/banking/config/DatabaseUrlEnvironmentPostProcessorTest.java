package com.northstar.banking.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class DatabaseUrlEnvironmentPostProcessorTest {
    @Test
    void decodesEncodedDatabaseCredentialsOnce() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("DATABASE_URL",
                "postgresql://bank%40user:p+ass%2525@db.example.com:5432/smart_banking?sslmode=require");

        new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(environment, null);

        assertEquals("jdbc:postgresql://db.example.com:5432/smart_banking?sslmode=require",
            environment.getProperty("spring.datasource.url"));
        assertEquals("bank@user", environment.getProperty("spring.datasource.username"));
        assertEquals("p+ass%25", environment.getProperty("spring.datasource.password"));
    }
}

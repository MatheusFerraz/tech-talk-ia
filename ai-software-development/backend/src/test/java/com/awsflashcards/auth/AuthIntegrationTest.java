package com.awsflashcards.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.junit.jupiter.api.Tag;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test-postgres")
class AuthIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.url", postgres::getJdbcUrl);
        registry.add("spring.flyway.user", postgres::getUsername);
        registry.add("spring.flyway.password", postgres::getPassword);
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.mail.host", () -> "localhost");
        registry.add("spring.mail.port", () -> "3025");
        registry.add("spring.session.jdbc.initialize-schema", () -> "never");
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private static final String REGISTER_JSON = """
            {"email":"integration@example.com","password":"IntTest1","displayName":"int_user"}
            """;

    @Test
    void endToEnd_registerLoginMeLogout() throws Exception {
        // Register
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("integration@example.com"))
                .andReturn();

        String setCookieHeader = registerResult.getResponse().getHeader("Set-Cookie");
        String sessionCookie = extractSessionCookie(setCookieHeader);

        // /me with session
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Cookie", sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("int_user"));

        // Logout
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(csrf())
                        .header("Cookie", sessionCookie))
                .andExpect(status().isNoContent());

        // /me after logout should return 401
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Cookie", sessionCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lockout_realPostgres_persistsAcrossRequests() throws Exception {
        String unique = "lock" + System.currentTimeMillis();
        String email = unique + "@example.com";
        String badBody = """
                {"email":"%s","password":"WrongPass1"}
                """.formatted(email);

        // Register user first
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Correct1","displayName":"%s"}
                                """.formatted(email, unique)))
                .andExpect(status().isCreated());

        // 5 failed login attempts
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(badBody));
        }

        // 6th attempt (fresh request) should be locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("AUTH004"));
    }

    private String extractSessionCookie(String setCookieHeader) {
        if (setCookieHeader == null) return "";
        for (String part : setCookieHeader.split(";")) {
            part = part.trim();
            if (part.startsWith("SESSION=")) return part;
        }
        return "";
    }
}

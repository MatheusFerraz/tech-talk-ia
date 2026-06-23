package com.awsflashcards.auth;

import com.awsflashcards.auth.dto.UserResponse;
import com.awsflashcards.auth.exception.AccountLockedException;
import com.awsflashcards.auth.exception.EmailAlreadyRegisteredException;
import com.awsflashcards.auth.exception.InvalidResetTokenException;
import com.awsflashcards.common.GlobalExceptionHandler;
import com.awsflashcards.config.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerWebMvcTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean AuthService authService;

    @Test
    void register_returns201AndUserResponse() throws Exception {
        UserResponse userResponse = new UserResponse(UUID.randomUUID(), "alice@example.com", "alice_aws");
        when(authService.register(any(), any())).thenReturn(userResponse);

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alice@example.com","password":"Hunter2024","displayName":"alice_aws"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.email").value("alice@example.com"))
                .andExpect(jsonPath("$.data.displayName").value("alice_aws"));
    }

    @Test
    void register_409OnDuplicateEmail() throws Exception {
        when(authService.register(any(), any())).thenThrow(new EmailAlreadyRegisteredException());

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alice@example.com","password":"Hunter2024","displayName":"alice_aws"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("AUTH001"));
    }

    @Test
    void login_401WithGenericError() throws Exception {
        when(authService.login(anyString(), anyString(), any()))
                .thenThrow(new org.springframework.security.authentication.BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alice@example.com","password":"WrongPass1"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH003"))
                .andExpect(jsonPath("$.error.message").value(not(containsString("user not found"))));
    }

    @Test
    void login_423WithLockedUntil() throws Exception {
        Instant lockedUntil = Instant.now().plus(15, ChronoUnit.MINUTES);
        when(authService.login(anyString(), anyString(), any()))
                .thenThrow(new AccountLockedException(lockedUntil));

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alice@example.com","password":"Hunter2024"}
                                """))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("AUTH004"))
                .andExpect(jsonPath("$.error.lockedUntil").exists());
    }

    @Test
    void logout_403WhenCsrfMissing() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isForbidden());
    }

    @Test
    void me_401WhenNoSession() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordForgot_alwaysReturns202() throws Exception {
        doNothing().when(authService).forgotPassword(anyString());

        mockMvc.perform(post("/api/v1/auth/password/forgot")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody@example.com"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.message").exists());
    }

    @Test
    void passwordReset_410OnExpiredToken() throws Exception {
        doThrow(new InvalidResetTokenException())
                .when(authService).resetPassword(anyString(), anyString());

        mockMvc.perform(post("/api/v1/auth/password/reset")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"expired-token","newPassword":"NewPass1234"}
                                """))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("AUTH006"));
    }
}

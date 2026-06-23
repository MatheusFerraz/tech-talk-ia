package com.awsflashcards.auth;

import com.awsflashcards.auth.dto.RegisterRequest;
import com.awsflashcards.auth.dto.UserResponse;
import com.awsflashcards.auth.exception.AccountLockedException;
import com.awsflashcards.auth.exception.DisplayNameTakenException;
import com.awsflashcards.auth.exception.EmailAlreadyRegisteredException;
import com.awsflashcards.auth.exception.InvalidResetTokenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private EmailService emailService;
    @Mock private HttpServletRequest httpRequest;
    @Mock private HttpSession httpSession;

    private PasswordEncoder passwordEncoder;
    private Clock clock;
    private LockoutPolicy lockoutPolicy;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        clock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        lockoutPolicy = new LockoutPolicy(5, 15, 15, clock);
        authService = new AuthService(
                userRepository, tokenRepository, passwordEncoder,
                lockoutPolicy, emailService, "http://localhost:4200", 30
        );
        lenient().when(httpRequest.getSession(true)).thenReturn(httpSession);
        lenient().when(httpRequest.getSession(false)).thenReturn(null);
    }

    @Test
    void register_success_returnsUserAndAutoLogsIn() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByDisplayNameIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse result = authService.register(
                new RegisterRequest("alice@example.com", "Hunter2024", "alice_aws"),
                httpRequest
        );

        assertThat(result.email()).isEqualTo("alice@example.com");
        assertThat(result.displayName()).isEqualTo("alice_aws");
        verify(userRepository).save(any(User.class));
        verify(httpRequest).getSession(true);
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("alice@example.com", "Hunter2024", "alice_aws"),
                httpRequest
        )).isInstanceOf(EmailAlreadyRegisteredException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicateDisplayName_throwsConflict() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByDisplayNameIgnoreCase("alice_aws")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("alice@example.com", "Hunter2024", "alice_aws"),
                httpRequest
        )).isInstanceOf(DisplayNameTakenException.class);
    }

    @Test
    void login_validCredentials_resetsFailedCounters() {
        User user = new User("alice@example.com", "alice_aws", passwordEncoder.encode("Hunter2024"));
        user.setFailedAttemptCount(2);
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.login("alice@example.com", "Hunter2024", httpRequest);

        assertThat(user.getFailedAttemptCount()).isZero();
        assertThat(user.getLastFailedAt()).isNull();
    }

    @Test
    void login_invalidCredentials_incrementsCounter() {
        User user = new User("alice@example.com", "alice_aws", passwordEncoder.encode("Hunter2024"));
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> authService.login("alice@example.com", "WrongPass1", httpRequest))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(user.getFailedAttemptCount()).isEqualTo(1);
        assertThat(user.getLastFailedAt()).isNotNull();
    }

    @Test
    void login_unknownEmail_genericError() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("nobody@example.com", "Hunter2024", httpRequest))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void login_fiveFailures_locksAccount() {
        User user = new User("alice@example.com", "alice_aws", passwordEncoder.encode("Hunter2024"));
        user.setFailedAttemptCount(4);
        user.setLastFailedAt(Instant.now(clock).minus(Duration.ofMinutes(5)));
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> authService.login("alice@example.com", "WrongPass1", httpRequest))
                .isInstanceOf(AccountLockedException.class);

        assertThat(user.getLockedUntil()).isNotNull();
    }

    @Test
    void login_duringLockout_rejects() {
        User user = new User("alice@example.com", "alice_aws", passwordEncoder.encode("Hunter2024"));
        user.setLockedUntil(Instant.now(clock).plus(Duration.ofMinutes(10)));
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login("alice@example.com", "Hunter2024", httpRequest))
                .isInstanceOf(AccountLockedException.class);
    }

    @Test
    void login_afterLockoutExpires_succeeds() {
        User user = new User("alice@example.com", "alice_aws", passwordEncoder.encode("Hunter2024"));
        user.setLockedUntil(Instant.now(clock).minus(Duration.ofMinutes(1)));
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse result = authService.login("alice@example.com", "Hunter2024", httpRequest);

        assertThat(result.email()).isEqualTo("alice@example.com");
    }

    @Test
    void forgotPassword_unknownEmail_returns202() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        authService.forgotPassword("nobody@example.com");

        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void forgotPassword_existingEmail_persistsHashedToken() {
        User user = new User("alice@example.com", "alice_aws", "hash");
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.forgotPassword("alice@example.com");

        verify(tokenRepository).save(any(PasswordResetToken.class));
        verify(emailService).sendPasswordResetEmail(eq("alice@example.com"), eq("alice_aws"), anyString());
    }

    @Test
    void resetPassword_validToken_updatesHashAndMarksUsed() {
        User user = new User("alice@example.com", "alice_aws", passwordEncoder.encode("OldPass1"));
        PasswordResetToken token = new PasswordResetToken(
                user,
                sha256("valid-raw-token"),
                Instant.now(clock).plus(Duration.ofMinutes(25))
        );
        when(tokenRepository.findByTokenHash(sha256("valid-raw-token"))).thenReturn(Optional.of(token));
        when(tokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        authService.resetPassword("valid-raw-token", "NewPass1");

        assertThat(token.getUsedAt()).isNotNull();
        assertThat(passwordEncoder.matches("NewPass1", user.getPasswordHash())).isTrue();
    }

    @Test
    void resetPassword_expiredToken_throws410() {
        User user = new User("alice@example.com", "alice_aws", "hash");
        PasswordResetToken token = new PasswordResetToken(
                user,
                sha256("expired-token"),
                Instant.now(clock).minus(Duration.ofMinutes(5))
        );
        when(tokenRepository.findByTokenHash(sha256("expired-token"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.resetPassword("expired-token", "NewPass1"))
                .isInstanceOf(InvalidResetTokenException.class);
    }

    @Test
    void resetPassword_reusedToken_throws410() {
        User user = new User("alice@example.com", "alice_aws", "hash");
        PasswordResetToken token = new PasswordResetToken(
                user,
                sha256("used-token"),
                Instant.now(clock).plus(Duration.ofMinutes(20))
        );
        token.setUsedAt(Instant.now(clock).minus(Duration.ofMinutes(5)));
        when(tokenRepository.findByTokenHash(sha256("used-token"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.resetPassword("used-token", "NewPass1"))
                .isInstanceOf(InvalidResetTokenException.class);
    }

    private String sha256(String input) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

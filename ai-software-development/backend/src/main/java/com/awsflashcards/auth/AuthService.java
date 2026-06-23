package com.awsflashcards.auth;

import com.awsflashcards.auth.dto.RegisterRequest;
import com.awsflashcards.auth.dto.UserResponse;
import com.awsflashcards.auth.exception.AccountLockedException;
import com.awsflashcards.auth.exception.DisplayNameTakenException;
import com.awsflashcards.auth.exception.EmailAlreadyRegisteredException;
import com.awsflashcards.auth.exception.InvalidResetTokenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@Transactional
public class AuthService {

    private static final int RESET_TOKEN_BYTES = 32;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final LockoutPolicy lockoutPolicy;
    private final EmailService emailService;
    private final String publicBaseUrl;
    private final int tokenExpiryMinutes;

    public AuthService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            LockoutPolicy lockoutPolicy,
            EmailService emailService,
            @Value("${app.public-base-url}") String publicBaseUrl,
            @Value("${app.password-reset.token-expiry-minutes:30}") int tokenExpiryMinutes) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.lockoutPolicy = lockoutPolicy;
        this.emailService = emailService;
        this.publicBaseUrl = publicBaseUrl;
        this.tokenExpiryMinutes = tokenExpiryMinutes;
    }

    public UserResponse register(RegisterRequest request, HttpServletRequest httpRequest) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new EmailAlreadyRegisteredException();
        }
        if (userRepository.existsByDisplayNameIgnoreCase(request.displayName())) {
            throw new DisplayNameTakenException();
        }

        User user = new User(
                request.email(),
                request.displayName(),
                passwordEncoder.encode(request.password())
        );
        user = userRepository.save(user);

        establishSession(user, httpRequest);

        return UserResponse.from(user);
    }

    public UserResponse login(String email, String password, HttpServletRequest httpRequest) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (lockoutPolicy.isLocked(user)) {
            throw new AccountLockedException(user.getLockedUntil());
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            lockoutPolicy.recordFailure(user);
            userRepository.save(user);
            if (lockoutPolicy.isLocked(user)) {
                throw new AccountLockedException(user.getLockedUntil());
            }
            throw new BadCredentialsException("Invalid credentials");
        }

        lockoutPolicy.recordSuccess(user);
        userRepository.save(user);
        establishSession(user, httpRequest);

        return UserResponse.from(user);
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        return UserResponse.from(user);
    }

    public void forgotPassword(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            String rawToken = generateSecureToken();
            String tokenHash = sha256Hex(rawToken);
            Instant expiresAt = Instant.now().plus(Duration.ofMinutes(tokenExpiryMinutes));

            PasswordResetToken resetToken = new PasswordResetToken(user, tokenHash, expiresAt);
            tokenRepository.save(resetToken);

            String resetUrl = publicBaseUrl + "/reset-password?token=" + rawToken;
            emailService.sendPasswordResetEmail(user.getEmail(), user.getDisplayName(), resetUrl);
        });
    }

    public void resetPassword(String rawToken, String newPassword) {
        String tokenHash = sha256Hex(rawToken);
        PasswordResetToken resetToken = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidResetTokenException::new);

        if (resetToken.isExpired() || resetToken.isUsed()) {
            throw new InvalidResetTokenException();
        }

        resetToken.setUsedAt(Instant.now());
        tokenRepository.save(resetToken);

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        lockoutPolicy.recordSuccess(user);
        userRepository.save(user);
    }

    private void establishSession(User user, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, List.of()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession(true);
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context
        );
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[RESET_TOKEN_BYTES];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}

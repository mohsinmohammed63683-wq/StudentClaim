package com.studentclaim.auth;

import com.studentclaim.auth.AuthDtos.LoginRequest;
import com.studentclaim.auth.AuthDtos.RegisterRequest;
import com.studentclaim.auth.AuthDtos.UserResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Lightweight in-memory student auth service (BCrypt password hashing + hashed opaque sessions).
 * Replace the internal maps with PostgreSQL repositories once database persistence is wired up.
 */
@Service
public class AuthService {

    public static final String SESSION_COOKIE_NAME = "sc_session";

    private final ConcurrentHashMap<String, StudentAccount> accountsByEmail = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, StudentAccount> accountsById = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, SessionRecord> sessionsByTokenHash = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();
    private final BCryptPasswordEncoder passwordEncoder;
    private final Duration sessionTtl;
    private final boolean cookieSecure;

    public AuthService(
            @Value("${studentclaim.auth.session-ttl-minutes:10080}") long sessionTtlMinutes,
            @Value("${studentclaim.auth.cookie-secure:false}") boolean cookieSecure,
            @Value("${studentclaim.auth.bcrypt-strength:10}") int bcryptStrength) {
        this.sessionTtl = Duration.ofMinutes(sessionTtlMinutes);
        this.cookieSecure = cookieSecure;
        this.passwordEncoder = new BCryptPasswordEncoder(bcryptStrength);
    }

    public AuthSession register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        String fullName = request.fullName().trim();
        StudentAccount account = new StudentAccount(
                UUID.randomUUID(),
                fullName,
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                false,
                Instant.now());

        StudentAccount existing = accountsByEmail.putIfAbsent(normalizedEmail, account);
        if (existing != null) {
            throw new AuthException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_REGISTERED",
                    "An account with this email already exists.");
        }
        accountsById.put(account.id(), account);
        String rawToken = createSession(account.id());
        return new AuthSession(toResponse(account), rawToken);
    }

    public AuthSession login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        StudentAccount account = accountsByEmail.get(normalizedEmail);
        if (account == null || !passwordEncoder.matches(request.password(), account.passwordHash())) {
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS",
                    "Invalid email or password.");
        }
        String rawToken = createSession(account.id());
        return new AuthSession(toResponse(account), rawToken);
    }

    public Optional<UserResponse> findUserBySessionToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        String tokenHash = sha256Hex(rawToken);
        SessionRecord session = sessionsByTokenHash.get(tokenHash);
        if (session == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(session.expiresAt())) {
            sessionsByTokenHash.remove(tokenHash);
            return Optional.empty();
        }
        StudentAccount account = accountsById.get(session.userId());
        return Optional.ofNullable(account).map(this::toResponse);
    }

    public void logout(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            sessionsByTokenHash.remove(sha256Hex(rawToken));
        }
    }

    public void markOnboardingComplete(UUID userId) {
        accountsById.computeIfPresent(userId, (id, account) -> {
            StudentAccount updated = new StudentAccount(
                    account.id(),
                    account.fullName(),
                    account.email(),
                    account.passwordHash(),
                    true,
                    account.createdAt());
            accountsByEmail.put(account.email(), updated);
            return updated;
        });
    }

    public Duration getSessionTtl() {
        return sessionTtl;
    }

    public boolean isCookieSecure() {
        return cookieSecure;
    }

    private String createSession(UUID userId) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        Instant expiresAt = Instant.now().plus(sessionTtl);
        sessionsByTokenHash.put(sha256Hex(rawToken), new SessionRecord(userId, expiresAt));
        return rawToken;
    }

    private UserResponse toResponse(StudentAccount account) {
        return new UserResponse(
                account.id(),
                account.fullName(),
                account.email(),
                account.onboardingComplete());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    public record AuthSession(UserResponse user, String sessionToken) {}

    private record StudentAccount(
            UUID id,
            String fullName,
            String email,
            String passwordHash,
            boolean onboardingComplete,
            Instant createdAt) {}

    private record SessionRecord(UUID userId, Instant expiresAt) {}
}

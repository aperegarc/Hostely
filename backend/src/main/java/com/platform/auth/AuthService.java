package com.platform.auth;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.auth.dto.AuthResponse;
import com.platform.auth.dto.LoginRequest;
import com.platform.auth.dto.RegisterRequest;
import com.platform.auth.dto.UserResponse;
import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.common.security.IssuedToken;
import com.platform.common.security.JwtService;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AnalyticsService analyticsService;
    private final AppProperties appProperties;
    private final AuthTokenRepository authTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final AuthMailService authMailService;
    private final com.platform.common.security.AuthCookieService authCookieService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AnalyticsService analyticsService,
            AppProperties appProperties,
            AuthTokenRepository authTokenRepository,
            RevokedTokenRepository revokedTokenRepository,
            AuthMailService authMailService,
            com.platform.common.security.AuthCookieService authCookieService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.analyticsService = analyticsService;
        this.appProperties = appProperties;
        this.authTokenRepository = authTokenRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.authMailService = authMailService;
        this.authCookieService = authCookieService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletResponse response) {
        if (!appProperties.getSecurity().isRegistrationEnabled()) {
            throw new DomainException("REGISTRATION_CLOSED", "Ahora mismo no admitimos cuentas nuevas. Inténtalo más adelante.", 403);
        }
        if (request.role() == Role.ADMIN) {
            throw DomainException.badRequest("No puedes registrarte como administrador");
        }
        if (request.role() != Role.HOSTELER && request.role() != Role.DISTRIBUTOR) {
            throw DomainException.badRequest("Elige si eres hostelero o distribuidor");
        }
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw DomainException.conflict("No se pudo completar el registro con este email");
        }
        boolean verify = appProperties.getSecurity().isEmailVerificationRequired();
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setStatus(verify ? UserStatus.PENDING : UserStatus.ACTIVE);
        user.setGdprConsentAt(Instant.now());
        userRepository.save(user);
        analyticsService.record(
                AnalyticsEventType.USER_REGISTERED,
                user.getId(),
                user.getId(),
                Map.of("role", user.getRole().name())
        );
        if (verify) {
            issueAndMail(user, AuthTokenPurpose.VERIFY_EMAIL, ChronoUnit.DAYS, 1);
            return AuthResponse.pending(user);
        }
        return issueSession(user, response);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        String email = normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> DomainException.unauthorized("Email o contraseña incorrectos"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw DomainException.unauthorized("Email o contraseña incorrectos");
        }
        if (user.getStatus() == UserStatus.SUSPENDED || user.getDeletedAt() != null) {
            throw DomainException.forbidden("Esta cuenta está suspendida");
        }
        if (user.getStatus() == UserStatus.PENDING) {
            throw DomainException.unprocessable("EMAIL_NOT_VERIFIED", "Confirm your email before signing in");
        }
        return issueSession(user, response);
    }

    @Transactional(readOnly = true)
    public UserResponse me(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        return UserResponse.from(user);
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response, UUID userId) {
        Object jti = request.getAttribute(com.platform.common.security.JwtAuthFilter.JTI_ATTRIBUTE);
        Object exp = request.getAttribute(com.platform.common.security.JwtAuthFilter.EXP_ATTRIBUTE);
        if (jti instanceof String id && !id.isBlank()) {
            RevokedToken revoked = new RevokedToken();
            revoked.setJti(id);
            revoked.setUserId(userId);
            revoked.setExpiresAt(exp instanceof Instant instant ? instant : Instant.now().plus(2, ChronoUnit.HOURS));
            revokedTokenRepository.save(revoked);
        }
        authCookieService.clear(response);
        analyticsService.record(AnalyticsEventType.SESSION_REVOKED, userId, userId);
    }

    @Transactional
    public AuthResponse verifyEmail(String rawToken, HttpServletResponse response) {
        AuthToken token = requireFreshToken(rawToken, AuthTokenPurpose.VERIFY_EMAIL);
        User user = token.getUser();
        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw DomainException.forbidden("Esta cuenta está suspendida");
        }
        user.setStatus(UserStatus.ACTIVE);
        token.setUsedAt(Instant.now());
        analyticsService.record(AnalyticsEventType.EMAIL_VERIFIED, user.getId(), user.getId());
        return issueSession(user, response);
    }

    @Transactional
    public void resendVerification(String email) {
        userRepository.findByEmailIgnoreCase(normalizeEmail(email)).ifPresent(user -> {
            if (user.getStatus() == UserStatus.PENDING) {
                issueAndMail(user, AuthTokenPurpose.VERIFY_EMAIL, ChronoUnit.DAYS, 1);
            }
        });
    }

    @Transactional
    public void forgotPassword(String email) {
        if (!appProperties.getMail().isEnabled()) {
            throw new DomainException(
                    "MAIL_DISABLED",
                    "Todavía no enviamos correos, así que no puedes recuperar la contraseña desde aquí. Pide ayuda a quien te presentó Hostely.",
                    503
            );
        }
        userRepository.findByEmailIgnoreCase(normalizeEmail(email)).ifPresent(user -> {
            if (user.getStatus() != UserStatus.SUSPENDED && user.getDeletedAt() == null) {
                issueAndMail(user, AuthTokenPurpose.RESET_PASSWORD, ChronoUnit.HOURS, 2);
            }
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String password) {
        AuthToken token = requireFreshToken(rawToken, AuthTokenPurpose.RESET_PASSWORD);
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setTokenValidAfter(Instant.now());
        token.setUsedAt(Instant.now());
        analyticsService.record(AnalyticsEventType.PASSWORD_RESET, user.getId(), user.getId());
    }

    public void invalidateSessions(User user) {
        user.setTokenValidAfter(Instant.now());
    }

    private AuthResponse issueSession(User user, HttpServletResponse response) {
        IssuedToken issued = jwtService.generateToken(user.getId(), user.getRole().name());
        long maxAge = Math.max(0, issued.expiresAt().toEpochMilli() - Instant.now().toEpochMilli());
        authCookieService.write(response, issued.token(), maxAge);
        return AuthResponse.session(issued.token(), user);
    }

    private void issueAndMail(User user, AuthTokenPurpose purpose, ChronoUnit unit, long amount) {
        String raw = randomToken();
        AuthToken token = new AuthToken();
        token.setUser(user);
        token.setPurpose(purpose);
        token.setTokenHash(sha256(raw));
        token.setExpiresAt(Instant.now().plus(amount, unit));
        authTokenRepository.save(token);
        if (purpose == AuthTokenPurpose.VERIFY_EMAIL) {
            authMailService.sendVerifyEmail(user.getEmail(), raw);
        } else {
            authMailService.sendPasswordReset(user.getEmail(), raw);
        }
    }

    private AuthToken requireFreshToken(String raw, AuthTokenPurpose purpose) {
        if (raw == null || raw.isBlank()) {
            throw DomainException.badRequest("El enlace no es válido o ha caducado. Pide uno nuevo.");
        }
        AuthToken token = authTokenRepository.findByTokenHashAndPurpose(sha256(raw.trim()), purpose)
                .orElseThrow(() -> DomainException.badRequest("El enlace no es válido o ha caducado. Pide uno nuevo."));
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw DomainException.badRequest("El enlace no es válido o ha caducado. Pide uno nuevo.");
        }
        return token;
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

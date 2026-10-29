package com.platform.common.security;

import com.platform.auth.RevokedTokenRepository;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String JTI_ATTRIBUTE = "hostely.jwt.jti";
    public static final String EXP_ATTRIBUTE = "hostely.jwt.exp";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final AuthCookieService authCookieService;

    public JwtAuthFilter(
            JwtService jwtService,
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository,
            AuthCookieService authCookieService
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.authCookieService = authCookieService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String token = extractToken(request);
        if (token != null) {
            try {
                Claims claims = jwtService.parse(token);
                UUID userId = UUID.fromString(claims.getSubject());
                String jti = claims.getId();
                if (jti != null && revokedTokenRepository.existsById(jti)) {
                    SecurityContextHolder.clearContext();
                } else {
                    userRepository.findById(userId)
                            .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                            .filter(user -> notInvalidated(user, claims))
                            .ifPresent(user -> {
                                authenticate(user);
                                if (jti != null) {
                                    request.setAttribute(JTI_ATTRIBUTE, jti);
                                }
                                if (claims.getExpiration() != null) {
                                    request.setAttribute(EXP_ATTRIBUTE, claims.getExpiration().toInstant());
                                }
                            });
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean notInvalidated(User user, Claims claims) {
        if (user.getTokenValidAfter() == null || claims.getIssuedAt() == null) {
            return true;
        }
        Instant issuedAt = claims.getIssuedAt().toInstant();
        return !issuedAt.isBefore(user.getTokenValidAfter());
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String name = authCookieService.cookieName();
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void authenticate(User user) {
        Role role = user.getRole();
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
        var authentication = new UsernamePasswordAuthenticationToken(user.getId(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}

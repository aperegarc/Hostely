package com.platform.common.security;

import com.platform.common.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long MINUTE = TimeUnit.MINUTES.toMillis(1);
    private static final long TEN_MINUTES = TimeUnit.MINUTES.toMillis(10);
    private static final long FIFTEEN_MINUTES = TimeUnit.MINUTES.toMillis(15);
    private static final long HOUR = TimeUnit.HOURS.toMillis(1);

    /**
     * La cabecera de IP del visitante se puede falsificar llamando al API sin pasar por la web. Por eso el
     * proxy común tiene su propio tope, más alto, que no se puede esquivar cambiando la cabecera.
     */
    private static final int SHARED_PROXY_FACTOR = 10;

    private final RateLimitService rateLimitService;
    private final AppProperties appProperties;

    public RateLimitFilter(RateLimitService rateLimitService, AppProperties appProperties) {
        this.rateLimitService = rateLimitService;
        this.appProperties = appProperties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!appProperties.getSecurity().isRateLimitEnabled()) {
            return true;
        }
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.startsWith("/actuator/health") || path.equals("/api/v1/billing/webhook");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String ip = clientIp(request);
        String path = request.getRequestURI();
        String method = request.getMethod();
        String userKey = currentUserKey(ip);

        if (!rateLimitService.tryAcquire("ip:" + ip, 180, MINUTE)) {
            reject(response);
            return;
        }
        if (!ip.equals(lastHop(request)) && !withinProxyLimits(lastHop(request), method, path)) {
            reject(response);
            return;
        }

        if (is(method, path, "POST", "/api/v1/auth/login")
                && !rateLimitService.tryAcquire("login:" + ip, 8, FIFTEEN_MINUTES)) {
            reject(response);
            return;
        }
        if (is(method, path, "POST", "/api/v1/auth/register")
                && !rateLimitService.tryAcquire("register:" + ip, 20, HOUR)) {
            reject(response);
            return;
        }
        if (is(method, path, "POST", "/api/v1/distributor/introductions")
                || path.startsWith("/api/v1/distributor/introductions/") && "POST".equals(method)
                || is(method, path, "POST", "/api/v1/distributor/opportunities") && path.endsWith("/introduce")) {
            if (!rateLimitService.tryAcquire("mail:" + userKey, 8, TEN_MINUTES)) {
                reject(response);
                return;
            }
        }
        if (is(method, path, "PUT", "/api/v1/distributors/me")
                && !rateLimitService.tryAcquire("profile:" + userKey, 10, MINUTE)) {
            reject(response);
            return;
        }
        if (isUpload(method, path) && !rateLimitService.tryAcquire("upload:" + userKey, 20, MINUTE)) {
            reject(response);
            return;
        }
        if (is(method, path, "POST", "/api/v1/needs")
                && !rateLimitService.tryAcquire("need:" + userKey, 20, MINUTE)) {
            reject(response);
            return;
        }

        if (is(method, path, "POST", "/api/v1/leads") && path.endsWith("/unlock")
                && !rateLimitService.tryAcquire("unlock:" + userKey, 10, MINUTE)) {
            reject(response);
            return;
        }
        if (is(method, path, "POST", "/api/v1/admin/credits/grant")
                && !rateLimitService.tryAcquire("grant:" + userKey, 20, HOUR)) {
            reject(response);
            return;
        }
        if ((is(method, path, "POST", "/api/v1/auth/forgot-password")
                || is(method, path, "POST", "/api/v1/auth/resend-verification")
                || is(method, path, "POST", "/api/v1/auth/verify-email")
                || is(method, path, "POST", "/api/v1/auth/reset-password"))
                && !rateLimitService.tryAcquire("auth-mail:" + ip, 8, HOUR)) {
            reject(response);
            return;
        }
        if (is(method, path, "POST", "/api/v1/hostelries/me/invites")
                && !rateLimitService.tryAcquire("invite:" + userKey, 8, HOUR)) {
            reject(response);
            return;
        }
        if (is(method, path, "POST", "/api/v1/credits/checkout")
                && !rateLimitService.tryAcquire("checkout:" + userKey, 10, HOUR)) {
            reject(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isUpload(String method, String path) {
        if (!"POST".equals(method)) {
            return false;
        }
        return path.contains("/catalog")
                || path.contains("/avatar")
                || path.contains("/cover")
                || path.contains("/photos")
                || path.contains("/promotions");
    }

    private boolean is(String method, String path, String expectedMethod, String prefix) {
        return expectedMethod.equals(method) && (path.equals(prefix) || path.startsWith(prefix + "/"));
    }

    private String currentUserKey(String ip) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UUID userId) {
            return userId.toString();
        }
        return ip;
    }

    private boolean withinProxyLimits(String hop, String method, String path) {
        if (!rateLimitService.tryAcquire("proxy:" + hop, 180 * SHARED_PROXY_FACTOR, MINUTE)) {
            return false;
        }
        if (is(method, path, "POST", "/api/v1/auth/login")) {
            return rateLimitService.tryAcquire("proxy-login:" + hop, 8 * SHARED_PROXY_FACTOR, FIFTEEN_MINUTES);
        }
        if (is(method, path, "POST", "/api/v1/auth/register")) {
            return rateLimitService.tryAcquire("proxy-register:" + hop, 20 * SHARED_PROXY_FACTOR, HOUR);
        }
        return true;
    }

    private String clientIp(HttpServletRequest request) {
        String header = appProperties.getSecurity().getClientIpHeader();
        if (header != null && !header.isBlank()) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank()) {
                return value.split(",")[0].trim();
            }
        }
        return lastHop(request);
    }

    private String lastHop(HttpServletRequest request) {
        if (appProperties.getSecurity().isTrustForwardedFor()) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                String[] hops = forwarded.split(",");
                return hops[hops.length - 1].trim();
            }
        }
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", "60");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"code\":\"RATE_LIMITED\",\"message\":\"Demasiadas peticiones seguidas. Espera un momento y vuelve a intentarlo.\"}"
        );
    }
}

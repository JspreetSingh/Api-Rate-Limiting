
package com.example.API.Rate.Limiting.filter;

import com.example.API.Rate.Limiting.ratelimit.RateLimitService;
import com.example.API.Rate.Limiting.security.JwtUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final JwtUtil jwtUtil;

    public RateLimitFilter(RateLimitService rateLimitService, JwtUtil jwtUtil) {
        this.rateLimitService = rateLimitService;
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/auth/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Missing or invalid Authorization header"
            );
            return;
        }

        String token = authHeader.substring(7);

        String userId;

        try {
            userId = jwtUtil.validateAndGetUserId(token);
        } catch (JwtException | IllegalArgumentException e) {
            response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Invalid or expired JWT"
            );
            return;
        }

        String path = request.getRequestURI();

        boolean allowed = rateLimitService.isAllowed(userId, path);

        if (!allowed) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("Too many requests");
            return;
        }

        filterChain.doFilter(request, response);
    }
}

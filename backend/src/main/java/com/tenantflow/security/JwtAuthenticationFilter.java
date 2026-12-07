package com.tenantflow.security;

import com.tenantflow.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final Tokens tokens;
    private final UserRepository users;

    JwtAuthenticationFilter(Tokens tokens, UserRepository users) {
        this.tokens = tokens;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        try {
            String authorization = request.getHeader("Authorization");
            if (authorization != null && authorization.startsWith("Bearer ")) {
                try {
                    Claims claims = tokens.verify(authorization.substring(7));
                    long tenantId = claims.get("tenantId", Long.class);
                    long userId = claims.get("userId", Long.class);
                    users.findByIdAndTenantIdAndActiveTrue(userId, tenantId)
                        .filter(user -> user.getRole().name().equals(claims.get("role", String.class)))
                        .ifPresent(user -> {
                            var identity = new TenantContext.Identity(tenantId, userId, user.getName(), user.getRole());
                            TenantContext.set(identity);
                            var auth = UsernamePasswordAuthenticationToken.authenticated(identity, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + identity.role())));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        });
                } catch (JwtException | IllegalArgumentException ignored) {
                    SecurityContextHolder.clearContext();
                }
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }
}

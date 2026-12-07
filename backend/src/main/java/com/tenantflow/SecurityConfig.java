package com.tenantflow;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableMethodSecurity
class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain security(HttpSecurity http, Tokens tokens, UserRepository users,
            ObjectMapper json, @Value("${app.frontend-url}") String frontend) throws Exception {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:5173", frontend));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);

        return http.cors(c -> c.configurationSource(source)).csrf(c -> c.disable())
            .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(c -> c
                .authenticationEntryPoint((req, res, ex) -> write(json, res, HttpStatus.UNAUTHORIZED, "Sign in to continue."))
                .accessDeniedHandler((req, res, ex) -> write(json, res, HttpStatus.FORBIDDEN, "You do not have permission.")))
            .authorizeHttpRequests(c -> c
                .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register-tenant").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(new JwtAuthenticationFilter(tokens, users), UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    private void write(ObjectMapper json, HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        json.writeValue(response.getOutputStream(), ApiErrors.body(status, message));
    }
}

@Component
class Tokens {
    private final SecretKey key;

    Tokens(@Value("${app.jwt-secret}") String secret, @Value("${app.demo}") boolean demo) {
        if (secret.isBlank() && !demo) {
            throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes.");
        }
        key = secret.isBlank() ? Jwts.SIG.HS256.key().build()
            : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder().subject(user.id.toString()).claim("tenantId", user.tenant.id)
            .claim("userId", user.id).claim("role", user.role.name())
            .issuedAt(Date.from(now)).expiration(Date.from(now.plus(Duration.ofHours(8))))
            .signWith(key).compact();
    }

    Claims verify(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}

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
                        .filter(user -> user.role.name().equals(claims.get("role", String.class)))
                        .ifPresent(user -> {
                            var identity = new TenantContext.Identity(tenantId, userId, user.name, user.role);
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

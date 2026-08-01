package com.example.microservice_notify.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.util.List;


@Component
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // JwtService: parses and validates JWT using the shared secret
    private final JwtService jwtService;

    // Routes JWT exceptions to GlobalExceptionHandler for structured JSON responses
    private final HandlerExceptionResolver resolver;

    public JwtAuthenticationFilter(JwtService jwtService,
                                    @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.jwtService = jwtService;
        this.resolver = resolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");


        if (header == null || !header.startsWith("Bearer ")) {
            log.debug("[notification-service] No Bearer token — passing through");
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring("Bearer ".length()).trim();

        try {

            Claims claims = jwtService.parseClaims(token);


            String subject = claims.getSubject();


            String role = claims.get("role", String.class);

            log.info("[notification-service] JWT claims — email: {}, role: {}", subject, role);

            if (subject != null && SecurityContextHolder.getContext().getAuthentication() == null) {


                List<SimpleGrantedAuthority> authorities =
                        List.of(new SimpleGrantedAuthority(role));


                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(subject, null, authorities);

                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));


                SecurityContextHolder.getContext().setAuthentication(auth);
                log.info("[notification-service] Auth set — user: {}, role: {}", subject, role);
            }

            filterChain.doFilter(request, response);

        } catch (ExpiredJwtException e) {
            log.warn("[notification-service] Token expired — {}", e.getMessage());
            resolver.resolveException(request, response, null, e);

        } catch (JwtException e) {

            log.error("[notification-service] Invalid JWT — {}", e.getMessage());
            resolver.resolveException(request, response, null, e);
        }
    }
}

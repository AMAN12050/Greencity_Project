package com.cognizant.greencity.ProjectService.filter;

import com.cognizant.greencity.ProjectService.util.JwtUtil;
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
public class JwtFilter extends OncePerRequestFilter {

    // Parses and validates JWT using the shared HMAC-SHA256 secret key
    private final JwtUtil jwtUtil;


    private final HandlerExceptionResolver resolver;

    public JwtFilter(JwtUtil jwtUtil,
                     @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.jwtUtil = jwtUtil;
        this.resolver = resolver;
    }


    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        try {


            String header = request.getHeader("Authorization");


            if (header == null || !header.startsWith("Bearer ")) {
                log.debug("[project-service] No Bearer token in request — passing through");
                filterChain.doFilter(request, response);
                return;
            }


            String token = header.substring(7);
            String email = jwtUtil.extractUsername(token); // from "sub" claim
            String role  = jwtUtil.extractRole(token);     // from "role" claim
            log.info("[project-service] Token claims — email: {}, role: {}", email, role);


            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {


                if (jwtUtil.validateToken(token)) {


                    List<SimpleGrantedAuthority> authorities =
                            List.of(new SimpleGrantedAuthority(role));


                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(email, null, authorities);


                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));


                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    log.info("[project-service] SecurityContext set — user: {}, role: {}", email, role);
                }
            }


            filterChain.doFilter(request, response);

        } catch (ExpiredJwtException e) {

            log.warn("[project-service] JWT expired — {}", e.getMessage());
            resolver.resolveException(request, response, null, e);

        } catch (JwtException e) {

            log.error("[project-service] Invalid JWT token — {}", e.getMessage());
            resolver.resolveException(request, response, null, e);
        }
    }
}

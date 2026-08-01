package com.example.microservice_notify.security;

import com.example.microservice_notify.exception.CustomAccessDeniedHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(CustomAccessDeniedHandler accessDeniedHandler) {
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                    JwtAuthenticationFilter jwtFilter) throws Exception {
        return http

                .csrf(csrf -> csrf.disable())


                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))


                .authorizeHttpRequests(auth -> auth

                        .requestMatchers("/api/notifications/**")
                                .hasAnyRole("ADMIN", "PLANNER", "CITIZEN", "COMPLIANCE", "AUDITOR")


                        .requestMatchers("/api/users/**").hasRole("ADMIN")

                        // Audit logs for ADMIN and AUDITOR roles
                        .requestMatchers("/api/audit-logs/**").hasAnyRole("ADMIN", "AUDITOR")

                        // Compliance records accessible to COMPLIANCE officers and ADMIN
                        .requestMatchers("/api/compliance-records/**").hasAnyRole("COMPLIANCE", "ADMIN", "AUDITOR")

                        // Project and resource data for PLANNER and ADMIN
                        .requestMatchers("/api/projects/**", "/api/resources/**").hasAnyRole("PLANNER", "ADMIN")

                        // Citizen and feedback accessible by CITIZEN, ADMIN, PLANNER
                        .requestMatchers("/api/feedback/**", "/api/citizen-reports/**")
                                .hasAnyRole("CITIZEN", "ADMIN", "PLANNER")

                        // Deny all other paths not explicitly listed
                        .anyRequest().denyAll()
                )


                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)

                .exceptionHandling(exception -> exception
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .build();
    }


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

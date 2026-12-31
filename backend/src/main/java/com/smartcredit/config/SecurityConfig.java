package com.smartcredit.config;

import com.smartcredit.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final String frontendOrigin;

    public SecurityConfig(
        JwtAuthenticationFilter jwtAuthenticationFilter,
        @Value("${smartcredit.frontend.origin:http://localhost:5173}") String frontendOrigin
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.frontendOrigin = frontendOrigin;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, authException) ->
                    writeErrorJson(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "Authentication is required or session has expired.")
                )
                .accessDeniedHandler((request, response, accessDeniedException) ->
                    writeErrorJson(response, HttpServletResponse.SC_FORBIDDEN, "ACCESS_DENIED", "You do not have permission to access this resource.")
                )
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/applications").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/applications/me").hasAuthority("SCOPE_ACCOUNT_AUTH")
                .requestMatchers(HttpMethod.POST, "/api/auth/first-time-login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/account-login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/cards/change-pin").hasAuthority("SCOPE_PIN_SETUP")
                .requestMatchers(HttpMethod.GET, "/api/customers/me").hasAnyAuthority("SCOPE_CUSTOMER_AUTH", "SCOPE_ACCOUNT_AUTH")
                .requestMatchers(HttpMethod.GET, "/api/cards/me").hasAnyAuthority("SCOPE_CUSTOMER_AUTH", "SCOPE_ACCOUNT_AUTH")
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").hasAnyAuthority("SCOPE_PIN_SETUP", "SCOPE_CUSTOMER_AUTH", "SCOPE_ACCOUNT_AUTH")
                .anyRequest().denyAll()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(frontendOrigin));
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private void writeErrorJson(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String correlationId = UUID.randomUUID().toString();
        String body = String.format(
            "{\"status\":%d,\"code\":\"%s\",\"message\":\"%s\",\"fieldErrors\":null,\"correlationId\":\"%s\"}",
            status, code, message, correlationId
        );
        response.getWriter().write(body);
    }
}

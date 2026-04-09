package com.fullstack.backend.config;

import com.fullstack.backend.service.GoogleOAuthSuccessHandler;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
/*  */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtFilter jwtFilter,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            GoogleOAuthSuccessHandler googleOAuthSuccessHandler,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/oauth2/**",
                                "/login/oauth2/**",
                                "/error"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/forgot-password",
                                "/api/auth/verify-otp",
                                "/api/auth/reset-password",
                                "/api/init/load-data"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/courses",
                                "/api/courses/published",
                                "/api/image-urls",
                                "/api/landing-stats",
                                "/api/video-links",
                                "/api/assignments/proxy",
                                "/api/profile-url/*"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/admin/**",
                                "/api/instructor/**",
                                "/api/student/**",
                                "/api/videos/admin/**"
                        ).authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/videos/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/videos/**", "/api/student/**", "/api/instructor/**", "/api/admin/**").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/**").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/**").authenticated()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .oauth2Login(oauth -> oauth
                        .successHandler(googleOAuthSuccessHandler)
                        .failureHandler((request, response, exception) -> redirectWithError(response, frontendBaseUrl, exception.getMessage()))
                )
                .build();
    }

    private void redirectWithError(HttpServletResponse response, String frontendBaseUrl, String message) throws IOException, ServletException {
        String encodedMessage = URLEncoder.encode(message == null ? "Google login failed." : message, StandardCharsets.UTF_8);
        response.sendRedirect(frontendBaseUrl + "/login?oauthError=" + encodedMessage);
    }
}

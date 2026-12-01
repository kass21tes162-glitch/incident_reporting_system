package com.bahrdar_university.incident_reporting_system.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public SecurityConfig(UserDetailsServiceImpl userDetailsService,
                          UserRepository userRepository,
                          ObjectMapper objectMapper) {
        this.userDetailsService = userDetailsService;
        this.userRepository     = userRepository;
        this.objectMapper       = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        // CSRF — cookie-based so the SPA can read the token
        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(requestHandler))

            .sessionManagement(session -> session
                .maximumSessions(5))

            .securityContext(ctx -> ctx
                .securityContextRepository(new HttpSessionSecurityContextRepository()))

            .authenticationProvider(authenticationProvider())

            .authorizeHttpRequests(auth -> auth
                // public endpoints
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET,  "/api/auth/csrf").permitAll()
                // everything else requires authentication
                .anyRequest().authenticated())

            // 401 for unauthenticated API calls instead of a redirect
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) ->
                    JsonResponses.error(response, objectMapper, 401, "Authentication required."))
                .accessDeniedHandler((request, response, e) ->
                    JsonResponses.error(response, objectMapper, 403, "Access denied.")))

            // check account status on every request
            .addFilterAfter(new ActiveAccountFilter(userRepository, objectMapper),
                UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}

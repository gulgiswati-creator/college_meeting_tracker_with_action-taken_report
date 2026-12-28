package com.college.meetingtracker.config;

import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return email -> {
            User user = userRepository.findByEmailIgnoreCase(email.trim())
                    .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));
            return org.springframework.security.core.userdetails.User.builder()
                    .username(user.getEmail())
                    .password(user.getPassword())
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                    .build();
        };
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService,
                                                            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   DaoAuthenticationProvider authenticationProvider,
                                                   SecurityContextRepository securityContextRepository,
                                                   ObjectMapper objectMapper) throws Exception {
        http
                .authenticationProvider(authenticationProvider)
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                // Stateless-style JSON API with session cookies using SameSite=Lax
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation().migrateSession()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                writeError(response, objectMapper, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Authentication required. Please log in."))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeError(response, objectMapper, HttpServletResponse.SC_FORBIDDEN,
                                        "You do not have permission to perform this action."))
                )
                .authorizeHttpRequests(auth -> auth
                        // Public static assets & login/logout
                        .requestMatchers("/", "/index.html", "/dashboard.html", "/meetings.html",
                                "/workspace.html", "/actions.html", "/mom.html", "/atr.html",
                                "/css/**", "/js/**", "/images/**", "/favicon.svg", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/logout").permitAll()

                        // Current user & dashboard
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/dashboard/**").hasAnyRole("HOD", "FACULTY", "PRINCIPAL", "SECRETARY")
                        .requestMatchers(HttpMethod.GET, "/api/users/**").hasAnyRole("HOD", "FACULTY", "PRINCIPAL", "SECRETARY")

                        // Meetings: HOD writes, all authenticated roles read
                        .requestMatchers(HttpMethod.GET, "/api/meetings/**").hasAnyRole("HOD", "FACULTY", "PRINCIPAL", "SECRETARY")
                        .requestMatchers(HttpMethod.POST, "/api/meetings/**").hasRole("HOD")
                        .requestMatchers(HttpMethod.PUT, "/api/meetings/**").hasRole("HOD")
                        .requestMatchers(HttpMethod.DELETE, "/api/meetings/**").hasRole("HOD")

                        // Agendas: HOD writes, all authenticated roles read
                        .requestMatchers(HttpMethod.GET, "/api/agendas/**").hasAnyRole("HOD", "FACULTY", "PRINCIPAL", "SECRETARY")
                        .requestMatchers(HttpMethod.POST, "/api/agendas/**").hasRole("HOD")
                        .requestMatchers(HttpMethod.PUT, "/api/agendas/**").hasRole("HOD")
                        .requestMatchers(HttpMethod.DELETE, "/api/agendas/**").hasRole("HOD")

                        // Actions: HOD assigns; HOD & FACULTY update (ownership verified in service); all read
                        .requestMatchers(HttpMethod.POST, "/api/actions/assign/**").hasRole("HOD")
                        .requestMatchers(HttpMethod.PUT, "/api/actions/*/status").hasAnyRole("HOD", "FACULTY")
                        .requestMatchers(HttpMethod.PATCH, "/api/actions/*/status").hasAnyRole("HOD", "FACULTY")
                        .requestMatchers(HttpMethod.GET, "/api/actions/**").hasAnyRole("HOD", "FACULTY", "PRINCIPAL", "SECRETARY")

                        // Reports: MoM & ATR generated dynamically from DB
                        .requestMatchers(HttpMethod.GET, "/api/reports/**").hasAnyRole("HOD", "FACULTY", "PRINCIPAL", "SECRETARY")

                        .anyRequest().authenticated()
                );

        return http.build();
    }

    private void writeError(HttpServletResponse response, ObjectMapper objectMapper, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of(
                "status", status,
                "error", status == 401 ? "Unauthorized" : "Forbidden",
                "message", message,
                "timestamp", Instant.now().toString()
        ));
    }
}

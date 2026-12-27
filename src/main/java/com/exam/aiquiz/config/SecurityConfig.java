package com.exam.aiquiz.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final CustomAuthenticationSuccessHandler authenticationSuccessHandler;
    private final Environment environment;

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        boolean h2ConsoleAllowed = h2ConsoleEnabled
                && environment != null
                && environment.acceptsProfiles(Profiles.of("h2", "dev"));

        http
            .authenticationProvider(authenticationProvider())
            .csrf(csrf -> {
                if (h2ConsoleAllowed) {
                    csrf.ignoringRequestMatchers("/h2-console/**");
                }
            })
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(
                    "/", "/home", "/login", "/access-denied",
                    "/css/**", "/js/**", "/images/**", "/favicon.ico", "/error"
                ).permitAll();
                if (h2ConsoleAllowed) {
                    auth.requestMatchers("/h2-console/**").hasRole("ADMIN");
                } else {
                    auth.requestMatchers("/h2-console/**").denyAll();
                }
                auth
                .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                .requestMatchers(
                    "/teacher/exams/*/results",
                    "/teacher/exams/*/results/export",
                    "/teacher/exams/*/attempts/*",
                    "/teacher/exams/*/monitor",
                    "/api/teacher/exams/*/proctoring",
                    "/api/teacher/exams/*/proctoring/**"
                ).hasAnyRole("TEACHER", "ADMIN")
                .requestMatchers("/teacher/**", "/api/teacher/**").hasRole("TEACHER")
                .requestMatchers("/student/**", "/api/student/**").hasRole("STUDENT")
                .requestMatchers("/api/ai/**").authenticated()
                .anyRequest().authenticated();
            })
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler(authenticationSuccessHandler)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/access-denied")
            )
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }
}

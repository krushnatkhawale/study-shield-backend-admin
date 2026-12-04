package com.studyshield.admin.config;

import com.studyshield.admin.security.BackendAuthenticationProvider;
import com.studyshield.admin.ui.LoginView;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    private final BackendAuthenticationProvider backendAuthenticationProvider;

    public SecurityConfiguration(BackendAuthenticationProvider backendAuthenticationProvider) {
        this.backendAuthenticationProvider = backendAuthenticationProvider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        // Placeholder so Spring Boot auto-config does not supply an in-memory
        // default. Real authentication is handled entirely by
        // BackendAuthenticationProvider; form-login credentials go straight
        // to that provider.
        return new InMemoryUserDetailsManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authenticationProvider(backendAuthenticationProvider);
        http.headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()));
        http.csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"));
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/h2-console/**", "/error", "/favicon.ico")
                .permitAll());

        return http.with(VaadinSecurityConfigurer.vaadin(), vaadin -> vaadin
                .loginView(LoginView.class, "/login?logout")
                .defaultSuccessUrl("/dashboard", true))
                .build();
    }
}

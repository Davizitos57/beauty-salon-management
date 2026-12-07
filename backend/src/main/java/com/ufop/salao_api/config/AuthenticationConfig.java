package com.ufop.salao_api.config;

import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ProfessionalRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AuthenticationConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            ProfessionalRepository professionalRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_USERNAME}") String adminUsername,
            @Value("${ADMIN_PASSWORD}") String adminPassword) {

        if (adminUsername.isBlank() || adminPassword.length() < 8) {
            throw new IllegalStateException("Configure um usuario e uma senha administrativa de pelo menos 16 caracteres");
        }

        String adminPasswordHash = passwordEncoder.encode(adminPassword);

        return username -> {
            String login = username == null ? "" : username.trim();

            if (login.equalsIgnoreCase(adminUsername)) {
                return User.withUsername(adminUsername)
                        .password(adminPasswordHash)
                        .roles("ADMIN")
                        .build();
            }

            Professional professional = professionalRepository
                    .findByEmailIgnoreCase(login)
                    .orElseThrow(() -> new UsernameNotFoundException("Credenciais invalidas"));

            return User.withUsername(professional.getEmail())
                    .password(professional.getPassword())
                    .roles(professional.isAdmin() ? "ADMIN" : "PROFESSIONAL")
                    .disabled(!professional.isActive())
                    .build();
        };
    }
}

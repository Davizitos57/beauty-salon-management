
package com.ufop.salao_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(Customizer.withDefaults())

            .csrf(csrf -> csrf.ignoringRequestMatchers(
                    PathPatternRequestMatcher.pathPattern(
                            HttpMethod.POST, "/appointments"
                    ),
                    PathPatternRequestMatcher.pathPattern(
                            HttpMethod.POST, "/appointments/actions"
                    ),
                    PathPatternRequestMatcher.pathPattern(
                            HttpMethod.POST, "/reviews"
                    ),
                    PathPatternRequestMatcher.pathPattern(
                            HttpMethod.POST, "/questions"
                    )
            ))

            .authorizeHttpRequests(auth -> auth

                    .requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()

                    .requestMatchers(HttpMethod.GET,
                            "/csrf",
                            "/services",
                            "/services/*/professionals",
                            "/appointments/availability",
                            "/appointments/actions/preview",
                            "/reviews/form"
                    ).permitAll()

                    .requestMatchers(HttpMethod.POST,
                            "/appointments",
                            "/appointments/actions",
                            "/reviews",
                            "/questions"
                    ).permitAll()

                    .requestMatchers("/error")
                    .permitAll()

                    .anyRequest()
                    .hasRole("ADMIN")
            )

            .httpBasic(Customizer.withDefaults())
            .formLogin(AbstractHttpConfigurer::disable);

        return http.build();
    }
}

package com.ufop.salao_api.config;

import com.ufop.salao_api.repositories.ProfessionalRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            ProfessionalRepository professionalRepository,
            @Value("${ADMIN_USERNAME}") String environmentAdmin)
            throws Exception {

        http
            .addFilterBefore(new AccountStateFilter(professionalRepository, environmentAdmin),
                    AuthorizationFilter.class)
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.ignoringRequestMatchers(
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/appointments"),
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/appointments/actions"),
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/reviews"),
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/questions")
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
                                "/reviews/form",
                                "/reviews/public"
                        ).permitAll()

                    .requestMatchers(HttpMethod.POST,
                            "/appointments",
                            "/appointments/actions",
                            "/reviews",
                            "/questions"
                    ).permitAll()

                    .requestMatchers("/error")
                    .permitAll()

                    // área da profissional: liberada rota a rota, com o filtro por dona nos controllers
                    .requestMatchers("/me", "/me/password", "/me/schedule")
                    .hasAnyRole("ADMIN", "PROFESSIONAL")
                    .requestMatchers(HttpMethod.GET,
                            "/auth/me",
                            "/dashboard",
                            "/appointments/agenda",
                            "/appointments/*/history",
                            "/appointments/*/reschedule-availability",
                            "/business-hours",
                            "/reviews",
                            // só a lista; sem admin, o controller devolve a versão reduzida
                            "/professionals",
                            "/questions",
                            "/questions/*",
                            "/questions/search/status"
                    ).hasAnyRole("ADMIN", "PROFESSIONAL")

                    .requestMatchers(HttpMethod.PATCH,
                            "/appointments/*/status",
                            "/appointments/*/reschedule",
                            "/questions/*/answer"
                    ).hasAnyRole("ADMIN", "PROFESSIONAL")

                    .anyRequest()
                    .hasRole("ADMIN")
                )

                .httpBasic(Customizer.withDefaults())
                .formLogin(form -> form
                        .loginProcessingUrl("/auth/login")
                        .successHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT))
                        .failureHandler((request, response, exception) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
                        .permitAll()
                )

                .logout(logout -> logout.logoutUrl("/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT))
                );

        return http.build();
    }
}
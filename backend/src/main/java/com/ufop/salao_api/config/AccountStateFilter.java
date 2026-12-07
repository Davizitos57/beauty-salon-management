package com.ufop.salao_api.config;

import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ProfessionalRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/**
 * Confere o cadastro a cada requisição: encerra sessões de contas desativadas ou que mudaram de
 * perfil ou e-mail, e obriga a troca da senha padrão antes de qualquer outra coisa.
 */
class AccountStateFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_WITH_DEFAULT_PASSWORD = Set.of(
            "GET /auth/me", "PUT /me/password", "GET /csrf", "POST /auth/logout",
            "GET /services", "GET /reviews/public");

    private final ProfessionalRepository professionalRepository;
    private final String environmentAdmin;

    AccountStateFilter(ProfessionalRepository professionalRepository, String environmentAdmin) {
        this.professionalRepository = professionalRepository;
        this.environmentAdmin = environmentAdmin;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || authentication.getName().equalsIgnoreCase(environmentAdmin)
                || "OPTIONS".equals(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        Optional<Professional> account = professionalRepository.findByEmailIgnoreCase(authentication.getName())
                .filter(Professional::isActive)
                .filter(professional -> hasRole(authentication, professional.isAdmin() ? "ROLE_ADMIN" : "ROLE_PROFESSIONAL"));
        if (account.isEmpty()) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (account.get().isMustChangePassword()
                && !ALLOWED_WITH_DEFAULT_PASSWORD.contains(request.getMethod() + " " + path)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Troque a senha padrão para continuar");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }
}

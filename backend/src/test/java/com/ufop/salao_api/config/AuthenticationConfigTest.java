
package com.ufop.salao_api.config;

import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ProfessionalRepository;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AuthenticationConfigTest {

    private final AuthenticationConfig config = new AuthenticationConfig();

    private final ProfessionalRepository repository =
            mock(ProfessionalRepository.class);

    private final PasswordEncoder encoder = config.passwordEncoder();

    private UserDetailsService criarServico() {
        return config.userDetailsService(
                repository,
                encoder,
                "elisete",
                "senha-administrativa-segura-123"
        );
    }

    @Test
    void deveAutenticarEliseteComoAdmin() {
        UserDetails usuario = criarServico()
                .loadUserByUsername("elisete");

        assertThat(usuario.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");

        assertThat(encoder.matches(
                "senha-administrativa-segura-123",
                usuario.getPassword()
        )).isTrue();
    }

    @Test
    void deveIdentificarProfissionalAtivo() {
        Professional profissional = mock(Professional.class);

        when(profissional.getEmail())
                .thenReturn("profissional@teste.com");
        when(profissional.getPassword())
                .thenReturn(encoder.encode("senha-profissional"));
        when(profissional.isActive()).thenReturn(true);

        when(repository.findByEmailIgnoreCase("profissional@teste.com"))
                .thenReturn(Optional.of(profissional));

        UserDetails usuario = criarServico()
                .loadUserByUsername("profissional@teste.com");

        assertThat(usuario.isEnabled()).isTrue();
        assertThat(usuario.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_PROFESSIONAL");
    }

    @Test
    void deveDesabilitarProfissionalInativo() {
        Professional profissional = mock(Professional.class);

        when(profissional.getEmail()).thenReturn("inativo@teste.com");
        when(profissional.getPassword())
                .thenReturn(encoder.encode("senha-profissional"));
        when(profissional.isActive()).thenReturn(false);

        when(repository.findByEmailIgnoreCase("inativo@teste.com"))
                .thenReturn(Optional.of(profissional));

        UserDetails usuario = criarServico()
                .loadUserByUsername("inativo@teste.com");

        assertThat(usuario.isEnabled()).isFalse();
    }

    @Test
    void deveRejeitarUsuarioInexistente() {
        when(repository.findByEmailIgnoreCase("desconhecido@teste.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> criarServico()
                .loadUserByUsername("desconhecido@teste.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}

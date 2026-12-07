package com.ufop.salao_api.professional;

import com.ufop.salao_api.config.AuthenticationConfig;
import com.ufop.salao_api.config.CorsConfig;
import com.ufop.salao_api.config.SecurityConfig;
import com.ufop.salao_api.controllers.*;
import com.ufop.salao_api.repositories.*;
import com.ufop.salao_api.services.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ProfessionalController.class, MeController.class, AuthController.class, QuestionController.class})
@Import({SecurityConfig.class, AuthenticationConfig.class, CorsConfig.class, CurrentUser.class})
@TestPropertySource(properties = {"ADMIN_USERNAME=admin", "ADMIN_PASSWORD=senha-administrativa-segura-123",
        "app.frontend-url=http://localhost:5174"})
class AccountAccessTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private ProfessionalManagementService management;
    @MockitoBean private ProfessionalRepository professionalRepository;
    @MockitoBean private ProfessionalServiceRepository professionalServiceRepository;
    @MockitoBean private ScheduleRepository scheduleRepository;
    @MockitoBean private QuestionService questionService;
    @MockitoBean private QuestionNotificationService questionNotificationService;

    private final ProfessionalFixtures f = new ProfessionalFixtures();

    @BeforeEach
    void setUp() {
        register(f.juliana);
        register(f.camila);
        f.camila.setAdmin(true);
        when(management.findAll()).thenReturn(List.of(f.juliana));
        when(management.updateOwn(any(), any())).thenReturn(f.juliana);
    }

    private void register(com.ufop.salao_api.entities.Professional professional) {
        professional.setPassword(passwordEncoder.encode("senha-profissional"));
        when(professionalRepository.findByEmailIgnoreCase(professional.getEmail()))
                .thenReturn(Optional.of(professional));
    }

    private static MockHttpServletRequestBuilder as(String email, MockHttpServletRequestBuilder request) {
        return request.with(httpBasic(email, "senha-profissional"));
    }

    private static MockHttpServletRequestBuilder juliana(MockHttpServletRequestBuilder request) {
        return as("juliana@salao.test", request);
    }

    private static MockHttpServletRequestBuilder elisete(MockHttpServletRequestBuilder request) {
        return as("camila@salao.test", request);
    }

    @Test
    void profissionalMarcadaComoAdminTemAcessoTotalEPerfilProprio() throws Exception {
        mockMvc.perform(elisete(get("/auth/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.professionalId").value(f.camila.getId().toString()));
        mockMvc.perform(elisete(get("/questions"))).andExpect(status().isOk());
        mockMvc.perform(elisete(get("/professionals")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Juliana"))
                .andExpect(jsonPath("$[0].password").doesNotHaveJsonPath());
    }

    @Test
    void profissionalComumNaoGerenciaProfissionais() throws Exception {
        String id = f.camila.getId().toString();
        mockMvc.perform(juliana(get("/professionals/{id}", id))).andExpect(status().isForbidden());
        mockMvc.perform(juliana(get("/professionals/{id}/schedule", id))).andExpect(status().isForbidden());
        mockMvc.perform(juliana(post("/professionals")).with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(juliana(put("/professionals/{id}", id)).with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(juliana(put("/professionals/{id}/schedule", id)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(juliana(patch("/professionals/{id}/status", id)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(juliana(post("/professionals/{id}/reset-password", id)).with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(management);
    }

    @Test
    void profissionalComumVeAsColegasSemDadosDeAcesso() throws Exception {
        f.camila.setCellphoneNumber("31988887777");
        com.ufop.salao_api.entities.Professional desativada =
                ProfessionalFixtures.professional("Fernanda", "fernanda@salao.test");
        desativada.setActive(false);
        when(management.findAll()).thenReturn(List.of(f.camila, desativada));

        mockMvc.perform(juliana(get("/professionals")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Camila"))
                .andExpect(jsonPath("$[0].cellphoneNumber").value("31988887777"))
                .andExpect(jsonPath("$[0].email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$[0].mustChangePassword").doesNotHaveJsonPath())
                .andExpect(jsonPath("$[0].admin").doesNotHaveJsonPath());
    }

    @Test
    void editaApenasOsPropriosDados() throws Exception {
        mockMvc.perform(juliana(put("/me")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ju\",\"email\":\"juliana@salao.test\",\"cellphoneNumber\":\"31999990000\"}"))
                .andExpect(status().isOk());

        verify(management).updateOwn(org.mockito.ArgumentMatchers.eq(f.juliana), any());
    }

    @Test
    void senhaPadraoSoPermiteConsultarASessaoETrocarASenha() throws Exception {
        f.juliana.setMustChangePassword(true);

        mockMvc.perform(juliana(get("/auth/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true));
        mockMvc.perform(juliana(get("/me"))).andExpect(status().isForbidden());
        mockMvc.perform(juliana(get("/me/schedule"))).andExpect(status().isForbidden());
        mockMvc.perform(juliana(put("/me/password")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"a\",\"newPassword\":\"nova-senha-1\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void contaDoEnvNaoTemPerfilEditavel() throws Exception {
        mockMvc.perform(get("/me").with(httpBasic("admin", "senha-administrativa-segura-123")))
                .andExpect(status().isNotFound());
    }
}

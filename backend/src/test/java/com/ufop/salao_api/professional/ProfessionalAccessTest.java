package com.ufop.salao_api.professional;

import com.ufop.salao_api.config.AuthenticationConfig;
import com.ufop.salao_api.config.CorsConfig;
import com.ufop.salao_api.config.SecurityConfig;
import com.ufop.salao_api.controllers.*;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.entities.ProfessionalService;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.*;
import com.ufop.salao_api.services.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AppointmentController.class, AuthController.class, MeController.class, ReviewController.class,
        QuestionController.class})
@Import({SecurityConfig.class, AuthenticationConfig.class, CorsConfig.class, CurrentUser.class})
@TestPropertySource(properties = {"ADMIN_USERNAME=elisete", "ADMIN_PASSWORD=senha-administrativa-segura-123",
        "app.frontend-url=http://localhost:5174"})
class ProfessionalAccessTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private AppointmentService appointmentService;
    @MockitoBean private AppointmentHistoryService historyService;
    @MockitoBean private AgendaService agendaService;
    @MockitoBean private AppointmentNotificationService notificationService;
    @MockitoBean private ReviewService reviewService;
    @MockitoBean private QuestionService questionService;
    @MockitoBean private QuestionNotificationService questionNotificationService;
    @MockitoBean private ProfessionalRepository professionalRepository;
    @MockitoBean private ProfessionalServiceRepository professionalServiceRepository;
    @MockitoBean private AppointmentItemRepository itemRepository;
    @MockitoBean private ScheduleRepository scheduleRepository;
    @MockitoBean private ProfessionalManagementService managementService;

    private final ProfessionalFixtures f = new ProfessionalFixtures();

    @BeforeEach
    void setUp() {
        f.juliana.setPassword(passwordEncoder.encode("senha-profissional"));
        when(professionalRepository.findByEmailIgnoreCase("juliana@salao.test"))
                .thenReturn(Optional.of(f.juliana));
        SalonService manicure = f.nails.getService();
        ProfessionalService link = new ProfessionalService();
        link.setProfessional(f.juliana);
        link.setService(manicure);
        when(professionalServiceRepository.findByProfessionalId(f.juliana.getId())).thenReturn(List.of(link));
    }

    private MockHttpServletRequestBuilder asJuliana(MockHttpServletRequestBuilder request) {
        return request.with(httpBasic("juliana@salao.test", "senha-profissional"));
    }

    private void ownsAppointment() {
        when(itemRepository.existsByAppointmentIdAndProfessionalId(f.shared.getId(), f.juliana.getId()))
                .thenReturn(true);
    }

    @Test
    void sessaoDaProfissionalTrazPerfilEServicos() throws Exception {
        mockMvc.perform(asJuliana(get("/auth/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PROFESSIONAL"))
                .andExpect(jsonPath("$.name").value("Juliana"))
                .andExpect(jsonPath("$.professionalId").value(f.juliana.getId().toString()))
                .andExpect(jsonPath("$.serviceIds[0]").value(f.nails.getService().getId().toString()));
    }

    @Test
    void sessaoDoAdminNaoTemProfissional() throws Exception {
        mockMvc.perform(get("/auth/me").with(httpBasic("elisete", "senha-administrativa-segura-123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.professionalId").isEmpty());
    }

    @Test
    void agendaUsaAProfissionalLogadaEIgnoraOParametro() throws Exception {
        mockMvc.perform(asJuliana(get("/appointments/agenda").param("professionalId", f.camila.getId().toString())))
                .andExpect(status().isOk());

        verify(agendaService).getProfessionalAgenda(any(), any(), any(), org.mockito.ArgumentMatchers.eq(f.juliana.getId()));
        verify(agendaService, never()).getAgenda(any(), any(), any(), any());
    }

    @Test
    void profissionalVeERespondeDuvidas() throws Exception {
        UUID id = UUID.randomUUID();
        var question = new com.ufop.salao_api.entities.Question();
        question.setId(id);
        when(questionService.responder(id, "Sim")).thenReturn(question);

        mockMvc.perform(asJuliana(get("/questions"))).andExpect(status().isOk());
        mockMvc.perform(asJuliana(patch("/questions/{id}/answer", id)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resposta\":\"Sim\"}"))
                .andExpect(status().isOk());

        verify(questionService).responder(id, "Sim");
    }

    @Test
    void profissionalNaoFazGestaoDeServicos() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(asJuliana(get("/services/admin"))).andExpect(status().isForbidden());
        mockMvc.perform(asJuliana(post("/services")).with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(asJuliana(put("/services/{id}", id)).with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(asJuliana(patch("/services/{id}/status", id)).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void profissionalVeSoAsPropriasAvaliacoes() throws Exception {
        mockMvc.perform(asJuliana(get("/reviews"))).andExpect(status().isOk());

        verify(reviewService).listar(f.juliana.getId());
    }

    @Test
    void agendamentoDeOutraProfissionalDevolve404() throws Exception {
        mockMvc.perform(asJuliana(patch("/appointments/{id}/status", UUID.randomUUID())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(asJuliana(get("/appointments/{id}/history", UUID.randomUUID())))
                .andExpect(status().isNotFound());

        verifyNoInteractions(appointmentService, historyService);
    }

    @Test
    void cancelarAvisaAClienteENaoExpoeOsItensDaColega() throws Exception {
        ownsAppointment();
        when(appointmentService.changeStatusOfProfessional(f.shared.getId(), f.juliana, AppointmentStatus.DENIED))
                .thenReturn(new AppointmentService.StatusChange(f.shared, List.of(f.nails)));
        when(notificationService.sendCanceled(f.shared, List.of(f.nails))).thenReturn(true);

        mockMvc.perform(asJuliana(patch("/appointments/{id}/status", f.shared.getId())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DENIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientNotified").value(true))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void criaAgendamentoSempreEmSeuProprioNome() throws Exception {
        when(appointmentService.createAppointment(any())).thenReturn(f.shared);

        mockMvc.perform(asJuliana(post("/appointments")).contentType(MediaType.APPLICATION_JSON)
                        .content(newAppointment(f.nails.getService().getId(), null)))
                .andExpect(status().isCreated());

        ArgumentCaptor<AppointmentRequest> sent = ArgumentCaptor.forClass(AppointmentRequest.class);
        verify(appointmentService).createAppointment(sent.capture());
        assertThat(sent.getValue().items().get(0).professionalId()).isEqualTo(f.juliana.getId());
    }

    @Test
    void naoCriaAgendamentoForaDaSuaArea() throws Exception {
        mockMvc.perform(asJuliana(post("/appointments")).contentType(MediaType.APPLICATION_JSON)
                        .content(newAppointment(f.hair.getService().getId(), null)))
                .andExpect(status().isForbidden());
        mockMvc.perform(asJuliana(post("/appointments")).contentType(MediaType.APPLICATION_JSON)
                        .content(newAppointment(f.nails.getService().getId(), f.camila.getId())))
                .andExpect(status().isForbidden());

        verifyNoInteractions(appointmentService);
    }

    private static String newAppointment(UUID serviceId, UUID professionalId) {
        String professional = professionalId == null ? "null" : "\"" + professionalId + "\"";
        return """
                {"client":{"name":"Ana","cellphoneNumber":"31999990000"},
                 "items":[{"serviceId":"%s","professionalId":%s,"date":"2026-12-10","startTime":"09:00"}]}
                """.formatted(serviceId, professional);
    }
}

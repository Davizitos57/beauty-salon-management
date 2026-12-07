package com.ufop.salao_api.config;

import com.ufop.salao_api.controllers.DashboardController;
import com.ufop.salao_api.controllers.QuestionController;
import com.ufop.salao_api.controllers.ServiceController;
import com.ufop.salao_api.controllers.CsrfController;
import com.ufop.salao_api.controllers.payloads.service.ServiceRequest;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.enums.Category;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.repositories.ProfessionalRepository;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.repositories.ServiceRepository;
import com.ufop.salao_api.services.DashboardService;
import com.ufop.salao_api.services.QuestionService;
import com.ufop.salao_api.services.ServiceManagementService;
import com.ufop.salao_api.services.QuestionNotificationService;
import com.ufop.salao_api.entities.enums.QuestionNotificationStatus;
import org.junit.jupiter.params.provider.EnumSource;
import com.ufop.salao_api.controllers.AuthController;
import com.ufop.salao_api.entities.Question;
import com.ufop.salao_api.entities.enums.QuestionStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.mock.web.MockHttpSession;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({DashboardController.class, ServiceController.class, QuestionController.class, CsrfController.class, AuthController.class})
@Import({SecurityConfig.class, AuthenticationConfig.class, CorsConfig.class,
        com.ufop.salao_api.services.CurrentUser.class})
@TestPropertySource(properties = {"ADMIN_USERNAME=elisete", "ADMIN_PASSWORD=senha-administrativa-segura-123", "app.frontend-url=http://localhost:5174"})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private ServiceRepository serviceRepository;

    @MockitoBean
    private ProfessionalServiceRepository professionalServiceRepository;

    @MockitoBean
    private ProfessionalRepository professionalRepository;

    @MockitoBean
    private QuestionService questionService;

    @MockitoBean
    private QuestionNotificationService questionNotificationService;

    @MockitoBean
    private ServiceManagementService serviceManagementService;

        @Test
        void visitantePodeConsultarServicos() throws Exception {
                when(serviceRepository.findByActiveTrue()).thenReturn(List.of());

                mockMvc.perform(get("/services"))
                        .andExpect(status().isOk());
        }

        @Test
        void visitanteNaoPodeAcessarDashboard() throws Exception {
                mockMvc.perform(get("/dashboard"))
                        .andExpect(status().isUnauthorized());

                verifyNoInteractions(dashboardService);
        }

        @Test
        void adminPodeAcessarDashboard() throws Exception {
                mockMvc.perform(get("/dashboard")
                                .with(httpBasic(
                                        "elisete",
                                        "senha-administrativa-segura-123"
                                )))
                        .andExpect(status().isOk());
        }

        @Test
        void adminComSenhaIncorretaNaoPodeAcessarDashboard()
                throws Exception {

                mockMvc.perform(get("/dashboard")
                                .with(httpBasic("elisete", "senha-incorreta")))
                        .andExpect(status().isUnauthorized());
        }

        @Test
        void profissionalNaoPodeAcessarGestaoDeServicos() throws Exception {
                configurarProfissional("profissional@teste.com", true);

                mockMvc.perform(get("/services/admin")
                                .with(httpBasic(
                                        "profissional@teste.com",
                                        "senha-profissional"
                                )))
                        .andExpect(status().isForbidden());
        }

        @Test
        void profissionalInativoNaoPodeAutenticar() throws Exception {
                configurarProfissional("inativo@teste.com", false);

                mockMvc.perform(get("/dashboard")
                                .with(httpBasic(
                                        "inativo@teste.com",
                                        "senha-profissional"
                                )))
                        .andExpect(status().isUnauthorized());
        }

        @Test
        void adminNaoPodeAlterarSemCsrf() throws Exception {
                mockMvc.perform(patch(
                                "/questions/" + UUID.randomUUID() + "/answer"
                        )
                                .with(httpBasic(
                                        "elisete",
                                        "senha-administrativa-segura-123"
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"resposta\":\"Teste\"}"))
                        .andExpect(status().isForbidden());

                verifyNoInteractions(questionService);
        }

        @ParameterizedTest
        @EnumSource(QuestionNotificationStatus.class)
        void adminPodeAlterarComCsrf(QuestionNotificationStatus notificationStatus) throws Exception {

        UUID id = UUID.randomUUID();

        Question question = new Question();

        question.setId(id);
        question.setResposta("Teste");
        question.setStatus(QuestionStatus.ANSWERED);
        question.setDataResposta(LocalDate.now());
        question.setContactPhone("31999990000");

        when(questionService.responder(id, "Teste"))
                .thenReturn(question);

        when(questionNotificationService.sendAnswer(question))
                .thenReturn(notificationStatus);

        mockMvc.perform(patch("/questions/{id}/answer", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                        "resposta": "Teste"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.resposta").value("Teste"))
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.contactPhone").value("31999990000"))
                .andExpect(jsonPath("$.notificationStatus")
                        .value(notificationStatus.name()));

        verify(questionService).responder(id, "Teste");
        verify(questionNotificationService).sendAnswer(question);
        }

        @Test
        void visitantePodeObterTokenCsrf() throws Exception {
                mockMvc.perform(get("/csrf"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.token").isNotEmpty())
                        .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
        }


        @Test
        void adminPodeCadastrarServico() throws Exception {
        SalonService service = new SalonService();
        service.setName("Corte feminino");
        service.setPrice(new BigDecimal("65.00"));
        service.setDuration(45);
        service.setCategory(Category.HAIR);

        when(serviceManagementService.criar(any(ServiceRequest.class)))
                .thenReturn(service);

        mockMvc.perform(post("/services")
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "Corte feminino",
                                "description": "Corte de cabelo",
                                "price": 65.00,
                                "duration": 45,
                                "category": "HAIR",
                                "popular": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Corte feminino"));

        verify(serviceManagementService)
                .criar(any(ServiceRequest.class));
        }

        @Test
        void adminNaoPodeCadastrarServicoInvalido() throws Exception {
        mockMvc.perform(post("/services")
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "",
                                "price": -10.00,
                                "duration": 0,
                                "category": "HAIR"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void visitanteNaoPodeCadastrarServico() throws Exception {
        mockMvc.perform(post("/services")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "Corte feminino",
                                "price": 65.00,
                                "duration": 45,
                                "category": "HAIR"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void adminNaoPodeCadastrarServicoSemCsrf() throws Exception {
        mockMvc.perform(post("/services")
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "Corte feminino",
                                "price": 65.00,
                                "duration": 45,
                                "category": "HAIR"
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(serviceManagementService);
        }


        @Test
        void adminPodeConsultarServicoPorId() throws Exception {
        UUID id = UUID.randomUUID();

        SalonService salonService = new SalonService();
        salonService.setId(id);
        salonService.setName("Corte feminino");

        when(serviceManagementService.buscarPorId(id))
                .thenReturn(salonService);

        mockMvc.perform(get("/services/{id}", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Corte feminino"));

        verify(serviceManagementService).buscarPorId(id);
        }

        @Test
        void visitanteNaoPodeConsultarServicoPorId() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(get("/services/{id}", id))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serviceManagementService);
        }

        private void configurarProfissional(String email, boolean ativo) {
                Professional profissional = mock(Professional.class);

                when(profissional.getEmail()).thenReturn(email);
                when(profissional.getPassword())
                        .thenReturn(passwordEncoder.encode("senha-profissional"));
                when(profissional.isActive()).thenReturn(ativo);

                when(professionalRepository.findByEmailIgnoreCase(email))
                        .thenReturn(Optional.of(profissional));
        }

        @Test
        void adminPodeAtualizarServico() throws Exception {
        UUID id = UUID.randomUUID();

        SalonService atualizado = new SalonService();
        atualizado.setId(id);
        atualizado.setName("Corte atualizado");
        atualizado.setPrice(new BigDecimal("80.00"));
        atualizado.setDuration(60);
        atualizado.setCategory(Category.HAIR);
        atualizado.setActive(true);

        when(serviceManagementService.atualizar(
                eq(id), any(ServiceRequest.class)))
                .thenReturn(atualizado);

        mockMvc.perform(put("/services/{id}", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "Corte atualizado",
                                "description": "Novo corte",
                                "price": 80.00,
                                "duration": 60,
                                "category": "HAIR",
                                "popular": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Corte atualizado"));

        verify(serviceManagementService)
                .atualizar(eq(id), any(ServiceRequest.class));
        }

        @Test
        void adminNaoPodeAtualizarServicoComDadosInvalidos()
                throws Exception {

        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/services/{id}", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "",
                                "price": -20.00,
                                "duration": 0,
                                "category": "HAIR"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void visitanteNaoPodeAtualizarServico() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/services/{id}", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "Corte atualizado",
                                "price": 80.00,
                                "duration": 60,
                                "category": "HAIR"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void adminNaoPodeAtualizarServicoSemCsrf() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/services/{id}", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "Corte atualizado",
                                "price": 80.00,
                                "duration": 60,
                                "category": "HAIR"
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void adminPodeDesativarServico() throws Exception {
        UUID id = UUID.randomUUID();

        SalonService service = new SalonService();
        service.setId(id);
        service.setName("Corte feminino");
        service.setActive(false);

        when(serviceManagementService.alterarStatus(id, false))
                .thenReturn(service);

        mockMvc.perform(patch("/services/{id}/status", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "active": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.active").value(false));

        verify(serviceManagementService).alterarStatus(id, false);
        }

        @Test
        void adminPodeReativarServico() throws Exception {
        UUID id = UUID.randomUUID();

        SalonService service = new SalonService();
        service.setId(id);
        service.setName("Corte feminino");
        service.setActive(true);

        when(serviceManagementService.alterarStatus(id, true))
                .thenReturn(service);

        mockMvc.perform(patch("/services/{id}/status", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "active": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        verify(serviceManagementService).alterarStatus(id, true);
        }

        @Test
        void adminNaoPodeAlterarStatusSemInformarActive() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(patch("/services/{id}/status", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void visitanteNaoPodeAlterarStatus() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(patch("/services/{id}/status", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "active": false
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void adminNaoPodeAlterarStatusSemCsrf() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(patch("/services/{id}/status", id)
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "active": false
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(serviceManagementService);
        }

        @Test
        void catalogoPublicoDeveMostrarSomenteServicosAtivos()
                throws Exception {

        SalonService ativo = new SalonService();
        ativo.setName("Corte feminino");
        ativo.setActive(true);

        when(serviceRepository.findByActiveTrue())
                .thenReturn(List.of(ativo));

        mockMvc.perform(get("/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Corte feminino"))
                .andExpect(jsonPath("$[0].active").value(true));

        verify(serviceRepository).findByActiveTrue();
        verify(serviceRepository, never()).findAll();
        }

        @Test
        void adminPodeListarServicosAtivosEInativos()
                throws Exception {

        SalonService ativo = new SalonService();
        ativo.setName("Corte feminino");
        ativo.setActive(true);

        SalonService inativo = new SalonService();
        inativo.setName("Manicure");
        inativo.setActive(false);

        when(serviceRepository.findAll())
                .thenReturn(List.of(ativo, inativo));

        mockMvc.perform(get("/services/admin")
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[1].active").value(false));

        verify(serviceRepository).findAll();
        }

        @Test
        void visitanteNaoPodeListarTodosOsServicos()
                throws Exception {

        mockMvc.perform(get("/services/admin"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serviceRepository);
        }

        @Test
        void adminPodeAutenticarComSessao() throws Exception {
        var resultado = mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("username", "elisete")
                        .param("password", "senha-administrativa-segura-123"))
                .andExpect(status().isNoContent())
                .andReturn();

        MockHttpSession sessao =
                (MockHttpSession) resultado.getRequest().getSession(false);

        assertNotNull(sessao);

        mockMvc.perform(get("/auth/me").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("elisete"));
        }

        @Test
        void senhaIncorretaNaoPermiteLogin() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("username", "elisete")
                        .param("password", "senha-incorreta"))
                .andExpect(status().isUnauthorized());
        }

        @Test
        void visitanteNaoPodeConsultarSessaoAdministrativa() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
        }

        @Test
        void loginSemCsrfDeveSerBloqueado() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .param("username", "elisete")
                        .param("password", "senha-administrativa-segura-123"))
                .andExpect(status().isForbidden());
        }

        @Test
        void loginAdminDevePermitirOrigemDoFrontend() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .header("Origin", "http://localhost:5174")
                        .with(csrf())
                        .param("username", "elisete")
                        .param("password", "senha-administrativa-segura-123"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(
                        "Access-Control-Allow-Origin",
                        "http://localhost:5174"
                ))
                .andExpect(header().string(
                        "Access-Control-Allow-Credentials",
                        "true"
                ));
        }

        @Test
        void visitantePodeCadastrarDuvidaComEmail() throws Exception {
        UUID id = UUID.randomUUID();

        Question question = new Question();
        question.setId(id);
        question.setStatus(QuestionStatus.PENDING);
        question.setContactEmail("maria@example.com");

        when(questionService.criar(
                "Maria Silva",
                "(31) 99999-0000",
                "maria@example.com",
                "Qual é o preço do corte?"
        )).thenReturn(question);

        mockMvc.perform(post("/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                        "name": "Maria Silva",
                                        "cellphoneNumber": "(31) 99999-0000",
                                        "email": "maria@example.com",
                                        "pergunta": "Qual é o preço do corte?"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.client").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.contactEmail").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.contactPhone").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.contactName").doesNotHaveJsonPath());

        verify(questionService).criar(
                "Maria Silva",
                "(31) 99999-0000",
                "maria@example.com",
                "Qual é o preço do corte?"
        );
        }

        @Test
        void visitantePodeCadastrarDuvidaSemEmail() throws Exception {
        Question question = new Question();
        question.setId(UUID.randomUUID());
        question.setStatus(QuestionStatus.PENDING);

        when(questionService.criar(
                "Ana Oliveira",
                "(31) 98888-0000",
                null,
                "Vocês atendem aos sábados?"
        )).thenReturn(question);

        mockMvc.perform(post("/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                        "name": "Ana Oliveira",
                                        "cellphoneNumber": "(31) 98888-0000",
                                        "pergunta": "Vocês atendem aos sábados?"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(questionService).criar(
                "Ana Oliveira",
                "(31) 98888-0000",
                null,
                "Vocês atendem aos sábados?"
        );
        }

        @ParameterizedTest
        @ValueSource(strings = {
                """
                {
                "name": "",
                "cellphoneNumber": "(31) 99999-0000",
                "pergunta": "Qual é o preço?"
                }
                """,
                """
                {
                "name": "Maria Silva",
                "cellphoneNumber": "",
                "pergunta": "Qual é o preço?"
                }
                """,
                """
                {
                "name": "Maria Silva",
                "cellphoneNumber": "123",
                "pergunta": "Qual é o preço?"
                }
                """,
                """
                {
                "name": "Maria Silva",
                "cellphoneNumber": "(31) 99999-0000",
                "email": "email-invalido",
                "pergunta": "Qual é o preço?"
                }
                """,
                """
                {
                "name": "Maria Silva",
                "cellphoneNumber": "(31) 99999-0000",
                "pergunta": ""
                }
                """
        })
        void visitanteNaoPodeCadastrarDuvidaInvalida(String body)
                throws Exception {

        mockMvc.perform(post("/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(questionService);
        }

        @Test
        void visitanteNaoPodeCadastrarDuvidaAcimaDoLimite()
                throws Exception {

        String body = """
                {
                        "name": "Maria Silva",
                        "cellphoneNumber": "(31) 99999-0000",
                        "pergunta": "%s"
                }
                """.formatted("a".repeat(256));

        mockMvc.perform(post("/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(questionService);
        }

        @Test
        void visitanteNaoPodeListarDuvidas() throws Exception {
        mockMvc.perform(get("/questions"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(questionService);
        }

        @Test
        void visitanteNaoPodeConsultarDuvidaPorId() throws Exception {
        mockMvc.perform(get("/questions/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(questionService);
        }

        @Test
        void visitanteNaoPodeResponderDuvida() throws Exception {
        mockMvc.perform(patch(
                        "/questions/{id}/answer",
                        UUID.randomUUID()
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                        "resposta": "Resposta indevida"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(questionService);
        }

        @Test
        void adminPodeListarDuvidas() throws Exception {
        when(questionService.buscarTodas())
                .thenReturn(List.of());

        mockMvc.perform(get("/questions")
                        .with(httpBasic(
                                "elisete",
                                "senha-administrativa-segura-123"
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(questionService).buscarTodas();
        }

}

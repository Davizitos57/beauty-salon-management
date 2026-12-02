package com.ufop.salao_api.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new SimulacaoController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void deveRetornar409ParaSobreposicao() throws Exception {
        mockMvc.perform(get("/teste/sobreposicao"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Conflito de agendamento"))
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_TIME_CONFLICT"));
    }

    @Test
    void deveRetornar409QuandoConflitoOcorreNoCommit() throws Exception {
        mockMvc.perform(get("/teste/conflito-commit"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("APPOINTMENT_TIME_CONFLICT"));
    }

    @Test
    void naoDeveConfundirOutrosErrosDeBancoComSobreposicao()
            throws Exception {
        mockMvc.perform(get("/teste/outro-erro"))
                .andExpect(status().isInternalServerError());
    }

    private static PSQLException erroPostgresSimulado() {
        ServerErrorMessage mensagem = mock(ServerErrorMessage.class);
        when(mensagem.getConstraint())
                .thenReturn("appointment_items_no_overlap");

        PSQLException exception = mock(PSQLException.class);
        when(exception.getSQLState()).thenReturn("23P01");
        when(exception.getServerErrorMessage()).thenReturn(mensagem);

        return exception;
    }

    @RestController
    public static class SimulacaoController {

        @GetMapping("/teste/sobreposicao")
        public void sobreposicao() {
            throw new DataIntegrityViolationException(
                    "Conflito de horário",
                    erroPostgresSimulado()
            );
        }

        @GetMapping("/teste/conflito-commit")
        public void conflitoNoCommit() {
            throw new TransactionSystemException(
                    "Falha durante o commit",
                    erroPostgresSimulado()
            );
        }

        @GetMapping("/teste/outro-erro")
        public void outroErro() {
            throw new DataIntegrityViolationException(
                    "Erro de banco não relacionado"
            );
        }
    }
}

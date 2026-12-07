package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.dashboard.DashboardAppointmentItem;
import com.ufop.salao_api.controllers.payloads.dashboard.DashboardResponse;
import com.ufop.salao_api.controllers.payloads.dashboard.ReviewSummary;
import com.ufop.salao_api.controllers.payloads.dashboard.StatusCount;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.services.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@org.springframework.context.annotation.Import(com.ufop.salao_api.services.CurrentUser.class)
@WithMockUser(username = "elisete", roles = "ADMIN")
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private com.ufop.salao_api.repositories.ProfessionalRepository professionalRepository;

    private static DashboardResponse sampleResponse() {
        LocalDate today = LocalDate.of(2026, 11, 26);
        DashboardAppointmentItem item = new DashboardAppointmentItem(UUID.randomUUID(), "AGD-ABC234",
                LocalTime.of(15, 30), LocalTime.of(16, 30), 60, "Maria", "Corte feminino", "Elisete",
                AppointmentStatus.RESCHEDULED, List.of());
        List<StatusCount> summary = Arrays.stream(AppointmentStatus.values())
                .map(s -> new StatusCount(s, 0))
                .toList();
        return new DashboardResponse(today, LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29),
                1, 1, 0, new BigDecimal("130.50"), summary, List.of(item), 2L, new ReviewSummary(4.9, 128));
    }

    @Test
    void semDataRepassaNullParaOServico() throws Exception {
        when(dashboardService.getDashboard(any())).thenReturn(sampleResponse());

        mockMvc.perform(get("/dashboard")).andExpect(status().isOk());

        verify(dashboardService).getDashboard(null);
    }

    @Test
    void comDataRepassaADataParseada() throws Exception {
        when(dashboardService.getDashboard(any())).thenReturn(sampleResponse());

        mockMvc.perform(get("/dashboard").param("date", "2026-11-29")).andExpect(status().isOk());

        verify(dashboardService).getDashboard(LocalDate.of(2026, 11, 29));
    }

    @Test
    void serializaContratoEsperado() throws Exception {
        when(dashboardService.getDashboard(any())).thenReturn(sampleResponse());

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceDate").value("2026-11-26"))
                .andExpect(jsonPath("$.weekStart").value("2026-11-23"))
                .andExpect(jsonPath("$.weekRevenue").value(130.5))
                .andExpect(jsonPath("$.statusSummary.length()").value(6))
                .andExpect(jsonPath("$.statusSummary[1].status").value("PENDING_CONFIRMATION"))
                .andExpect(jsonPath("$.statusSummary[5].status").value("RESCHEDULED"))
                .andExpect(jsonPath("$.todayAgenda[0].startTime").value("15:30:00"))
                .andExpect(jsonPath("$.todayAgenda[0].status").value("RESCHEDULED"))
                .andExpect(jsonPath("$.reviews.average").value(4.9))
                .andExpect(jsonPath("$.reviews.total").value(128));
    }

    @Test
    void dataInvalidaRetorna400() throws Exception {
        mockMvc.perform(get("/dashboard").param("date", "abc")).andExpect(status().isBadRequest());
    }
}

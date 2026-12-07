package com.ufop.salao_api.professional;

import com.ufop.salao_api.controllers.payloads.agenda.AgendaView;
import com.ufop.salao_api.entities.Review;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.QuestionRepository;
import com.ufop.salao_api.repositories.ReviewRepository;
import com.ufop.salao_api.services.AgendaService;
import com.ufop.salao_api.services.DashboardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProfessionalScopeTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final ProfessionalFixtures f = new ProfessionalFixtures();
    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final QuestionRepository questions = mock(QuestionRepository.class);
    private final ReviewRepository reviews = mock(ReviewRepository.class);
    private final Clock clock = Clock.fixed(ProfessionalFixtures.DAY.atTime(8, 0).atZone(ZONE).toInstant(), ZONE);

    @BeforeEach
    void setUp() {
        f.nails.setStatus(AppointmentItemStatus.CONFIRMED);
        when(repository.findByProfessionalItemInRange(eq(f.juliana.getId()), any(), any()))
                .thenReturn(List.of(f.shared));
        when(repository.findByProfessional(f.juliana.getId())).thenReturn(List.of(f.shared));
        when(reviews.findByProfessional(f.juliana.getId())).thenReturn(List.of(new Review(f.shared, 5, "ótimo")));
    }

    @Test
    void agendaMostraSoOsItensEValoresDela() {
        var agenda = new AgendaService(repository, clock)
                .getProfessionalAgenda(AgendaView.DAILY, ProfessionalFixtures.DAY, null, f.juliana.getId());

        var appointment = agenda.days().get(0).appointments().get(0);
        assertThat(appointment.items()).extracting("serviceName").containsExactly("Manicure");
        assertThat(appointment.professionalNames()).isEqualTo("Juliana");
        assertThat(appointment.totalPrice()).isEqualByComparingTo("40");
        assertThat(appointment.status()).isEqualTo(AppointmentStatus.CONFIRMED);
        assertThat(appointment.shared()).isTrue();
        assertThat(agenda.summary().expectedRevenue()).isEqualByComparingTo("40");
        // a entidade original não é alterada
        assertThat(f.shared.getItems()).hasSize(2);
        assertThat(f.shared.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
    }

    @Test
    void dashboardContaSoOQueEDela() {
        when(questions.countByStatus(com.ufop.salao_api.entities.enums.QuestionStatus.PENDING)).thenReturn(2L);

        var dashboard = new DashboardService(repository, questions, reviews, clock)
                .getDashboard(null, f.juliana.getId());

        assertThat(dashboard.todayCount()).isEqualTo(1);
        assertThat(dashboard.weekRevenue()).isEqualByComparingTo(new BigDecimal("40"));
        assertThat(dashboard.todayAgenda().get(0).serviceName()).isEqualTo("Manicure");
        assertThat(dashboard.pendingQuestions()).isEqualTo(2);
        assertThat(dashboard.reviews().total()).isEqualTo(1);
    }
}

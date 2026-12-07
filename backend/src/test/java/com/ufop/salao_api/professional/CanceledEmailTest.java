package com.ufop.salao_api.professional;

import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.services.AppointmentNotificationService;
import com.ufop.salao_api.services.EmailService;
import com.ufop.salao_api.services.templates.AppointmentEmailTemplate;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CanceledEmailTest {

    private final ProfessionalFixtures f = new ProfessionalFixtures();
    private final EmailService emailService = mock(EmailService.class);
    private final AppointmentEmailTemplate template = template();

    private static AppointmentEmailTemplate template() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return new AppointmentEmailTemplate(engine, Clock.systemUTC());
    }

    @Test
    void listaOQueFoiCanceladoEOQueContinua() {
        f.nails.setStatus(AppointmentItemStatus.CANCELED);

        String text = template.canceledText(f.shared, List.of(f.nails));
        String html = template.canceledHtml(f.shared, List.of(f.nails));

        assertThat(text).containsSubsequence("Cancelado:", "Manicure", "Continua marcado:", "Corte");
        assertThat(html).contains("Manicure", "Corte", "Continua marcado");
    }

    @Test
    void lembreteNaoListaServicoCancelado() {
        f.nails.setStatus(AppointmentItemStatus.CANCELED);

        String text = template.reminderText(f.shared, "http://c", "http://x", java.time.Instant.now());

        assertThat(text).contains("Corte").doesNotContain("Manicure");
    }

    @Test
    void naoEnviaAvisoParaEmailFicticio() {
        f.shared.getClient().setEmail("cliente@example.com");
        var service = new AppointmentNotificationService(emailService, template,
                mock(AppointmentTokenService.class), "http://localhost:5173", Clock.systemUTC());

        assertThat(service.sendCanceled(f.shared, List.of(f.nails))).isFalse();
        verifyNoInteractions(emailService);
    }
}

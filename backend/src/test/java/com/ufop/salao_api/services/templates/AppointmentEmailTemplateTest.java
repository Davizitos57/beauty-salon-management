package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Appointment;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static com.ufop.salao_api.support.AppointmentFixtures.addItem;
import static com.ufop.salao_api.support.AppointmentFixtures.appointment;
import static org.assertj.core.api.Assertions.assertThat;

class AppointmentEmailTemplateTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final Path PREVIEW_DIR = Path.of("build", "email-preview");

    private final AppointmentEmailTemplate template = new AppointmentEmailTemplate(
            engine(), Clock.fixed(Instant.parse("2026-11-25T12:00:00Z"), ZONE));
    private final Appointment appointment = appointment(LocalDate.of(2026, 11, 26), LocalTime.of(14, 30));

    private static SpringTemplateEngine engine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }

    @Test
    void lembreteContemDadosEBotoes() throws IOException {
        String confirmUrl = "http://localhost:5173/agendamento/acao?token=CONFIRMA.abc";
        String cancelUrl = "http://localhost:5173/agendamento/acao?token=CANCELA.def";

        String html = template.reminderHtml(appointment, confirmUrl, cancelUrl,
                Instant.parse("2026-11-26T00:00:00Z"));
        save("appointment-reminder.html", html);

        assertThat(html)
                .contains("Lembrete do seu horário")
                .contains("Maria")
                .contains("AGD-ABC234")
                .contains("Corte feminino")
                .contains("Elisete")
                .contains("26/11/2026")
                .contains("quinta-feira")
                .contains("14:30 às 15:30")
                .contains("href=\"" + confirmUrl + "\"")
                .contains("href=\"" + cancelUrl + "\"")
                .contains("Confirmar presença")
                .contains("Cancelar agendamento")
                .contains("25/11 às 21:00") // 00:00 UTC = 21:00 em Brasília
                .contains("cid:logo")
                .doesNotContainPattern("\\sth:[a-z]+=");
    }

    @Test
    void lembreteEmTextoPuroContemOsLinks() {
        String text = template.reminderText(appointment, "http://x/confirmar", "http://x/cancelar",
                Instant.parse("2026-11-26T00:00:00Z"));

        assertThat(text).contains("http://x/confirmar", "http://x/cancelar", "AGD-ABC234");
    }

    @Test
    void criacaoContemDadosESemBotoes() throws IOException {
        String html = template.createdHtml(appointment, appointment.getItems());
        save("appointment-created.html", html);

        assertThat(html)
                .contains("Agendamento realizado")
                .contains("AGD-ABC234")
                .doesNotContain("Confirmar presença")
                .doesNotContainPattern("\\sth:[a-z]+=");
    }

    @Test
    void criacaoComVariosServicosListaTodos() {
        addItem(appointment, "Escova", "Joana", LocalDateTime.of(2026, 11, 26, 15, 30), 45);

        String html = template.createdHtml(appointment, appointment.getItems());
        String text = template.createdText(appointment, appointment.getItems());

        assertThat(html).contains("Corte feminino", "Escova", "Joana", "14:30 às 15:30", "15:30 às 16:15");
        assertThat(text).contains("Serviço 1: Corte feminino", "Serviço 2: Escova", "Profissional: Joana");
    }

    @Test
    void lembreteUsaODiaDoPrimeiroServicoMesmoForaDeOrdem() {
        addItem(appointment, "Manicure", "Joana", LocalDateTime.of(2026, 11, 26, 9, 0), 30);

        String text = template.reminderText(appointment, "http://x/c", "http://x/x",
                Instant.parse("2026-11-26T00:00:00Z"));

        assertThat(text).contains("Data: 26/11/2026 (quinta-feira)");
        assertThat(text.indexOf("Manicure")).isLessThan(text.indexOf("Corte feminino"));
    }

    @Test
    void nomeDoClienteEhEscapado() {
        appointment.getClient().setName("<script>alert(1)</script>");

        assertThat(template.createdHtml(appointment, appointment.getItems())).doesNotContain("<script>");
    }

    /** Salva o HTML renderizado em build/email-preview para visualização no navegador. */
    private static void save(String name, String html) throws IOException {
        Files.createDirectories(PREVIEW_DIR);
        Files.writeString(PREVIEW_DIR.resolve(name), html.replace("cid:logo", "../../src/main/resources/static/email/logo.png"),
                StandardCharsets.UTF_8);
    }
}

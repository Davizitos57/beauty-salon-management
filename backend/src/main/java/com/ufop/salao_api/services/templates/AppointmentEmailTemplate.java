package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.services.EmailService;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Client;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Monta o conteúdo (HTML + texto puro) dos e-mails de agendamento.
 * Os HTMLs ficam em {@code resources/templates/email/}.
 */
@Component
public class AppointmentEmailTemplate {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEEE", PT_BR);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", PT_BR);
    private static final DateTimeFormatter EXPIRES = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm", PT_BR);

    private final ITemplateEngine templateEngine;
    private final Clock clock;
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        StringBuilder detalhes = new StringBuilder();
        for (int i = 0; i < itens.size(); i++) {
                AppointmentItem item = itens.get(i);

    public AppointmentEmailTemplate(ITemplateEngine templateEngine, Clock clock) {
        this.templateEngine = templateEngine;
        this.clock = clock;
    }

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("HH:mm");

    public String createdHtml(Appointment appointment,List<AppointmentItem> itens) {
        return templateEngine.process("email/appointment-created", baseContext(appointment));
    }

    public String createdText(Appointment appointment, List<AppointmentItem> itens) {
        StringBuilder detalhes = new StringBuilder();

        detalhes.append("""
                        Serviço %d: %s
                        Profissional: %s
                        Data: %s
                        Horário: %s às %s

                        """.formatted(
                i + 1,
                item.getService().getName(),
                item.getProfessional().getName(),
                item.getStartDateTime().format(dateFormatter),
                item.getStartDateTime().format(timeFormatter),
                item.getEndDateTime().format(timeFormatter)
        ));
    }
        return """
                Olá, %s! Tudo bem?

                Seu agendamento foi realizado com sucesso!
                Ficamos felizes em receber você no Salão da Elisete.

                Confira os detalhes do seu agendamento:

                Código da reserva: %s
                Serviço: %s
                Profissional: %s
                Data: %s (%s)
                Horário: %s

                Um dia antes do atendimento você receberá um e-mail para
                confirmar sua presença ou cancelar o horário.

                Caso precise alterar seu horário, entre em contato conosco
                com antecedência, informando o código da sua reserva.

                Agradecemos pela preferência e esperamos você!

                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                appointment.getClient().getName(),
                appointment.getReservationCode(),
                appointment.getService().getName(),
                appointment.getProfessional().getName(),
                formatDate(appointment),
                formatWeekday(appointment),
                formatTimeRange(appointment)
        );
    }

    // --------------------------------------------------------------- lembrete

    public String reminderHtml(Appointment appointment, String confirmUrl, String cancelUrl, Instant expiresAt) {
        Context context = baseContext(appointment);
        context.setVariable("confirmUrl", confirmUrl);
        context.setVariable("cancelUrl", cancelUrl);
        context.setVariable("expiresAt", formatExpires(expiresAt));
        return templateEngine.process("email/appointment-reminder", context);
    }

    public String reminderText(Appointment appointment, String confirmUrl, String cancelUrl, Instant expiresAt) {
        return """
                Olá, %s! Tudo bem?

                Passando para lembrar do seu horário de amanhã no Salão da Elisete.

                Código da reserva: %s
                Serviço: %s
                Profissional: %s
                Data: %s (%s)
                Horário: %s

                Confirme sua presença:
                %s

                Não vai conseguir vir? Cancele para liberarmos o horário:
                %s

                Os links ficam disponíveis até %s. Depois disso, entre em
                contato com o salão informando o código da sua reserva.

                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                appointment.getClient().getName(),
                appointment.getReservationCode(),
                appointment.getService().getName(),
                appointment.getProfessional().getName(),
                formatDate(appointment),
                formatWeekday(appointment),
                formatTimeRange(appointment),
                confirmUrl,
                cancelUrl,
                formatExpires(expiresAt)
        );
    }

    // ---------------------------------------------------------------- helpers

    private Context baseContext(Appointment appointment) {
        Context context = new Context(PT_BR);
        context.setVariable("logoCid", "cid:" + EmailService.LOGO_CID);
        context.setVariable("clientName", firstName(appointment.getClient().getName()));
        context.setVariable("reservationCode", appointment.getReservationCode());
        context.setVariable("serviceName", appointment.getService().getName());
        context.setVariable("professionalName", appointment.getProfessional().getName());
        context.setVariable("date", formatDate(appointment));
        context.setVariable("weekday", formatWeekday(appointment));
        context.setVariable("timeRange", formatTimeRange(appointment));
        return context;
    }

    private static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "";
        }
        return fullName.trim().split("\\s+")[0];
    }

    private static String formatDate(Appointment appointment) {
        return appointment.getDate().format(DATE);
    }

    private static String formatWeekday(Appointment appointment) {
        return appointment.getDate().format(WEEKDAY);
    }

    private static String formatTimeRange(Appointment appointment) {
        return appointment.getStartDateTime().format(TIME) + " às " + appointment.getEndDateTime().format(TIME);
    }

    private String formatExpires(Instant expiresAt) {
        return expiresAt.atZone(clock.getZone()).format(EXPIRES);
    }
}

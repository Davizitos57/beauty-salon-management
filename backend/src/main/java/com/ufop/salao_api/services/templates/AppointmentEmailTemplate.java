package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.services.AppointmentSchedule;
import com.ufop.salao_api.services.EmailService;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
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

    public AppointmentEmailTemplate(ITemplateEngine templateEngine, Clock clock) {
        this.templateEngine = templateEngine;
        this.clock = clock;
    }

    /** Um serviço já formatado para exibição no e-mail. */
    public record ItemView(String serviceName, String professionalName, String timeRange) {
    }

    // ---------------------------------------------------------------- criação

    public String createdHtml(Appointment appointment, List<AppointmentItem> items) {
        return templateEngine.process("email/appointment-created", baseContext(appointment, items));
    }

    public String createdText(Appointment appointment, List<AppointmentItem> items) {
        return """
                Olá, %s! Tudo bem?

                Seu agendamento foi realizado com sucesso!
                Ficamos felizes em receber você no Salão da Elisete.

                Confira os detalhes do seu agendamento:

                Código da reserva: %s
                Data: %s (%s)

                %s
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
                formatDate(items),
                formatWeekday(items),
                itemsText(items)
        );
    }

    // --------------------------------------------------------------- lembrete

    public String reminderHtml(Appointment appointment, String confirmUrl, String cancelUrl, Instant expiresAt) {
        Context context = baseContext(appointment, appointment.getItems());
        context.setVariable("confirmUrl", confirmUrl);
        context.setVariable("cancelUrl", cancelUrl);
        context.setVariable("expiresAt", formatExpires(expiresAt));
        return templateEngine.process("email/appointment-reminder", context);
    }

    public String reminderText(Appointment appointment, String confirmUrl, String cancelUrl, Instant expiresAt) {
        List<AppointmentItem> items = appointment.getItems();
        return """
                Olá, %s! Tudo bem?

                Passando para lembrar do seu horário de amanhã no Salão da Elisete.

                Código da reserva: %s
                Data: %s (%s)

                %s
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
                formatDate(items),
                formatWeekday(items),
                itemsText(items),
                confirmUrl,
                cancelUrl,
                formatExpires(expiresAt)
        );
    }

    // ---------------------------------------------------------------- helpers

    private Context baseContext(Appointment appointment, List<AppointmentItem> items) {
        Context context = new Context(PT_BR);
        context.setVariable("logoCid", "cid:" + EmailService.LOGO_CID);
        context.setVariable("clientName", firstName(appointment.getClient().getName()));
        context.setVariable("reservationCode", appointment.getReservationCode());
        context.setVariable("date", formatDate(items));
        context.setVariable("weekday", formatWeekday(items));
        context.setVariable("startTime", firstStart(items).format(TIME));
        context.setVariable("items", itemViews(items));
        return context;
    }

    static List<ItemView> itemViews(List<AppointmentItem> items) {
        LocalDate firstDate = firstStart(items).toLocalDate();
        return AppointmentSchedule.sortedItems(items).stream()
                .map(item -> new ItemView(
                        item.getService().getName(),
                        item.getProfessional().getName(),
                        formatTimeRange(item, firstDate)))
                .toList();
    }

    private static String itemsText(List<AppointmentItem> items) {
        List<ItemView> views = itemViews(items);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < views.size(); i++) {
            ItemView view = views.get(i);
            String label = views.size() > 1 ? "Serviço " + (i + 1) : "Serviço";
            text.append(label).append(": ").append(view.serviceName()).append('\n')
                    .append("Profissional: ").append(view.professionalName()).append('\n')
                    .append("Horário: ").append(view.timeRange()).append("\n\n");
        }
        return text.toString();
    }

    private static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "";
        }
        return fullName.trim().split("\\s+")[0];
    }

    private static LocalDateTime firstStart(List<AppointmentItem> items) {
        return AppointmentSchedule.sortedItems(items).get(0).getStartDateTime();
    }

    private static String formatDate(List<AppointmentItem> items) {
        return firstStart(items).format(DATE);
    }

    private static String formatWeekday(List<AppointmentItem> items) {
        return firstStart(items).format(WEEKDAY);
    }

    /** "14:00 às 15:00"; inclui a data quando o serviço cai em outro dia. */
    private static String formatTimeRange(AppointmentItem item, LocalDate firstDate) {
        String range = item.getStartDateTime().format(TIME) + " às " + item.getEndDateTime().format(TIME);
        LocalDate itemDate = item.getStartDateTime().toLocalDate();
        return itemDate.equals(firstDate) ? range : itemDate.format(DATE) + ", " + range;
    }

    private String formatExpires(Instant expiresAt) {
        return expiresAt.atZone(clock.getZone()).format(EXPIRES);
    }
}

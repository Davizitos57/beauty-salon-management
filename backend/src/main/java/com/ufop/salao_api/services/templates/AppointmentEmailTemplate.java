package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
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

    public record ItemView(String serviceName, String professionalName, String timeRange) {
    }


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


    public String reminderHtml(Appointment appointment, String confirmUrl, String cancelUrl, Instant expiresAt) {
        Context context = baseContext(appointment, AppointmentSchedule.activeItems(appointment));
        context.setVariable("confirmUrl", confirmUrl);
        context.setVariable("cancelUrl", cancelUrl);
        context.setVariable("expiresAt", formatExpires(expiresAt));
        return templateEngine.process("email/appointment-reminder", context);
    }

    public String reminderText(Appointment appointment, String confirmUrl, String cancelUrl, Instant expiresAt) {
        List<AppointmentItem> items = AppointmentSchedule.activeItems(appointment);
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


    public String reviewRequestHtml(Appointment appointment, String reviewUrl) {
        Context context = baseContext(appointment, AppointmentSchedule.activeItems(appointment));
        context.setVariable("reviewUrl", reviewUrl);
        return templateEngine.process("email/review-request", context);
    }

    public String reviewRequestText(Appointment appointment, String reviewUrl) {
        List<AppointmentItem> items = AppointmentSchedule.activeItems(appointment);
        return """
                Olá, %s! Tudo bem?

                Foi um prazer receber você no Salão da Elisete.
                Conte como foi o atendimento abaixo:

                Código da reserva: %s
                Data: %s (%s)

                %s
                Avalie em menos de um minuto:
                %s

                O link fica disponível por 30 dias.

                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                appointment.getClient().getName(),
                appointment.getReservationCode(),
                formatDate(items),
                formatWeekday(items),
                itemsText(items),
                reviewUrl
        );
    }

    public String rescheduledHtml(Appointment appointment, LocalDateTime previousStart, String reason,
                                  String confirmUrl, String cancelUrl, Instant expiresAt) {
        return rescheduledHtml(appointment, previousStart,
                firstStart(AppointmentSchedule.activeItems(appointment)), reason, confirmUrl, cancelUrl, expiresAt);
    }

    public String rescheduledHtml(Appointment appointment, LocalDateTime previousStart, LocalDateTime newStart,
                                  String reason, String confirmUrl, String cancelUrl, Instant expiresAt) {
        Context context = rescheduledContext(appointment, previousStart, reason);
        context.setVariable("date", newStart.format(DATE));
        context.setVariable("weekday", newStart.format(WEEKDAY));
        context.setVariable("startTime", newStart.format(TIME));
        context.setVariable("hasActions", confirmUrl != null && cancelUrl != null);
        context.setVariable("confirmUrl", confirmUrl);
        context.setVariable("cancelUrl", cancelUrl);
        context.setVariable("expiresAt", expiresAt == null ? null : formatExpires(expiresAt));
        return templateEngine.process("email/appointment-rescheduled", context);
    }

    public String rescheduledText(Appointment appointment, LocalDateTime previousStart, String reason,
                                  String confirmUrl, String cancelUrl, Instant expiresAt) {
        return rescheduledText(appointment, previousStart,
                firstStart(AppointmentSchedule.activeItems(appointment)), reason, confirmUrl, cancelUrl, expiresAt);
    }

    public String rescheduledText(Appointment appointment, LocalDateTime previousStart, LocalDateTime newStart,
                                  String reason, String confirmUrl, String cancelUrl, Instant expiresAt) {
        List<AppointmentItem> items = AppointmentSchedule.activeItems(appointment);
        String reasonBlock = normalize(reason) == null ? "" : "Motivo: " + normalize(reason) + "\n\n";
        String actions = confirmUrl != null && cancelUrl != null
                ? """
                Os links do e-mail anterior deixaram de valer. Para o novo horário:

                Confirmar novo horário:
                %s

                Não poderá nesse horário? Cancele para liberarmos a vaga:
                %s

                Os links ficam disponíveis até %s. Depois disso, entre em contato
                com o salão informando o código da sua reserva.
                """.formatted(confirmUrl, cancelUrl, formatExpires(expiresAt))
                : """
                Os links do e-mail anterior deixaram de valer. Para confirmar ou cancelar,
                entre em contato com o salão informando o código da sua reserva.
                """;
        return """
                Olá, %s! Tudo bem?

                Precisamos alterar o horário do seu atendimento no Salão da Elisete.
                Pedimos desculpas pelo transtorno.

                Código da reserva: %s

                Horário anterior: %s (%s), %s
                Novo horário:     %s (%s), %s

                %s%s
                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                appointment.getClient().getName(),
                appointment.getReservationCode(),
                previousStart.format(DATE), previousStart.format(WEEKDAY), previousStart.format(TIME),
                newStart.format(DATE), newStart.format(WEEKDAY), newStart.format(TIME),
                itemsText(items) + reasonBlock,
                actions
        );
    }

    private Context rescheduledContext(Appointment appointment, LocalDateTime previousStart, String reason) {
        Context context = baseContext(appointment, AppointmentSchedule.activeItems(appointment));
        context.setVariable("previousDate", previousStart.format(DATE));
        context.setVariable("previousWeekday", previousStart.format(WEEKDAY));
        context.setVariable("previousTime", previousStart.format(TIME));
        context.setVariable("reason", normalize(reason));
        return context;
    }

    public String canceledHtml(Appointment appointment, List<AppointmentItem> canceledItems) {
        Context context = baseContext(appointment, canceledItems);
        List<AppointmentItem> remaining = remainingItems(appointment, canceledItems);
        context.setVariable("remaining", remaining.isEmpty() ? List.of() : itemViews(remaining));
        context.setVariable("remainingDate", remaining.isEmpty() ? null : formatDate(remaining));
        return templateEngine.process("email/appointment-canceled", context);
    }

    public String canceledText(Appointment appointment, List<AppointmentItem> canceledItems) {
        List<AppointmentItem> remaining = remainingItems(appointment, canceledItems);
        String remainingBlock = remaining.isEmpty()
                ? ""
                : "Continua marcado:\n\nData: " + formatDate(remaining) + "\n" + itemsText(remaining);
        return """
                Olá, %s! Tudo bem?

                Precisamos cancelar um horário seu no Salão da Elisete.
                Pedimos desculpas pelo transtorno.

                Código da reserva: %s

                Cancelado:

                Data: %s (%s)
                %s%s
                Para marcar um novo horário, entre em contato com o salão
                ou agende pelo nosso site.

                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                appointment.getClient().getName(),
                appointment.getReservationCode(),
                formatDate(canceledItems),
                formatWeekday(canceledItems),
                itemsText(canceledItems),
                remainingBlock
        );
    }

    private static List<AppointmentItem> remainingItems(Appointment appointment, List<AppointmentItem> canceled) {
        return appointment.getItems().stream()
                .filter(item -> item.getStatus() != AppointmentItemStatus.CANCELED && !canceled.contains(item))
                .toList();
    }

    private static String normalize(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }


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

    private static String formatTimeRange(AppointmentItem item, LocalDate firstDate) {
        String range = item.getStartDateTime().format(TIME) + " às " + item.getEndDateTime().format(TIME);
        LocalDate itemDate = item.getStartDateTime().toLocalDate();
        return itemDate.equals(firstDate) ? range : itemDate.format(DATE) + ", " + range;
    }

    private String formatExpires(Instant expiresAt) {
        return expiresAt.atZone(clock.getZone()).format(EXPIRES);
    }
}

package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.entities.enums.AppointmentAction;
import com.ufop.salao_api.entities.enums.StatusEmail;
import com.ufop.salao_api.services.templates.AppointmentEmailTemplate;
import com.ufop.salao_api.services.token.AppointmentToken;
import com.ufop.salao_api.services.token.AppointmentTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class AppointmentNotificationService {

    static final String ACTION_PATH = "/agendamento/acao";

    private final EmailService emailService;
    private final AppointmentEmailTemplate emailTemplate;
    private final AppointmentTokenService tokenService;
    private final String frontendUrl;
    private final Clock clock;

    static final Duration MIN_ACTION_WINDOW = Duration.ofHours(1);
    static final Duration MAX_ACTION_VALIDITY = Duration.ofHours(72);

    public AppointmentNotificationService(EmailService emailService,
                                          AppointmentEmailTemplate emailTemplate,
                                          AppointmentTokenService tokenService,
                                          @Value("${app.frontend-url}") String frontendUrl,
                                          Clock clock) {
        this.emailService = emailService;
        this.emailTemplate = emailTemplate;
        this.tokenService = tokenService;
        this.frontendUrl = frontendUrl;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendCreated(Appointment appointment, List<AppointmentItem> itens) {
        if (!hasEmail(appointment)) {
            return;
        }
        Email email = new Email();
        email.setEmailTo(appointment.getClient().getEmail());
        email.setSubject("Agendamento realizado - Salão da Elisete");
        email.setText(emailTemplate.createdText(appointment, itens));
        email.setHtml(emailTemplate.createdHtml(appointment, itens));

        emailService.sendEmail(email);
    }

    public boolean sendReminder(Appointment appointment) {
        if (!hasEmail(appointment)) {
            return false;
        }
        AppointmentToken confirmToken = tokenService.generate(appointment, AppointmentAction.CONFIRM);
        AppointmentToken cancelToken = tokenService.generate(appointment, AppointmentAction.CANCEL);

        String confirmUrl = actionUrl(confirmToken);
        String cancelUrl = actionUrl(cancelToken);

        Email email = new Email();
        email.setEmailTo(appointment.getClient().getEmail());
        email.setSubject("Lembrete: confirme seu horário de amanhã - Salão da Elisete");
        email.setText(emailTemplate.reminderText(appointment, confirmUrl, cancelUrl, confirmToken.expiresAt()));
        email.setHtml(emailTemplate.reminderHtml(appointment, confirmUrl, cancelUrl, confirmToken.expiresAt()));

        return emailService.sendEmail(email).getStatusEmail() == StatusEmail.SENT;
    }

    static final String REVIEW_PATH = "/avaliacao";
    static final Duration REVIEW_VALIDITY = Duration.ofDays(30);

    public boolean sendReviewRequest(Appointment appointment) {
        if (!hasEmail(appointment)) {
            return false;
        }
        AppointmentToken token = tokenService.generate(appointment, AppointmentAction.REVIEW, REVIEW_VALIDITY);
        String reviewUrl = UriComponentsBuilder.fromUriString(frontendUrl)
                .path(REVIEW_PATH)
                .queryParam("token", token.value())
                .build()
                .toUriString();

        Email email = new Email();
        email.setEmailTo(appointment.getClient().getEmail());
        email.setSubject("Como foi seu atendimento? - Salão da Elisete");
        email.setText(emailTemplate.reviewRequestText(appointment, reviewUrl));
        email.setHtml(emailTemplate.reviewRequestHtml(appointment, reviewUrl));

        return emailService.sendEmail(email).getStatusEmail() == StatusEmail.SENT;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean sendRescheduled(Appointment appointment, LocalDateTime previousStart, String reason) {
        return rescheduled(appointment, previousStart, null, reason);
    }

    /** Reagendamento de parte do atendimento: {@code newStart} é o novo horário do serviço movido. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean sendRescheduled(Appointment appointment, LocalDateTime previousStart, LocalDateTime newStart,
                                   String reason) {
        return rescheduled(appointment, previousStart, newStart, reason);
    }

    /** Avisa o que foi cancelado pelo salão e o que continua marcado. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean sendCanceled(Appointment appointment, List<AppointmentItem> canceledItems) {
        if (!hasEmail(appointment) || isFictitious(appointment)) {
            return false;
        }
        Email email = new Email();
        email.setEmailTo(appointment.getClient().getEmail());
        email.setSubject("Horário cancelado - Salão da Elisete");
        email.setText(emailTemplate.canceledText(appointment, canceledItems));
        email.setHtml(emailTemplate.canceledHtml(appointment, canceledItems));
        return emailService.sendEmail(email).getStatusEmail() == StatusEmail.SENT;
    }

    private static boolean isFictitious(Appointment appointment) {
        return appointment.getClient().getEmail().trim().toLowerCase().endsWith("@example.com");
    }

    private boolean rescheduled(Appointment appointment, LocalDateTime previousStart, LocalDateTime newStart,
                                String reason) {
        if (!hasEmail(appointment)) {
            return false;
        }

        Duration untilStart = Duration.between(LocalDateTime.now(clock), AppointmentSchedule.firstStart(appointment));
        String confirmUrl = null;
        String cancelUrl = null;
        Instant expiresAt = null;
        if (untilStart.compareTo(MIN_ACTION_WINDOW) >= 0) {
            Duration validity = untilStart.compareTo(MAX_ACTION_VALIDITY) < 0 ? untilStart : MAX_ACTION_VALIDITY;
            AppointmentToken confirmToken = tokenService.generate(appointment, AppointmentAction.CONFIRM, validity);
            AppointmentToken cancelToken = tokenService.generate(appointment, AppointmentAction.CANCEL, validity);
            confirmUrl = actionUrl(confirmToken);
            cancelUrl = actionUrl(cancelToken);
            expiresAt = confirmToken.expiresAt();
        }

        Email email = new Email();
        email.setEmailTo(appointment.getClient().getEmail());
        email.setSubject("Seu horário foi alterado - Salão da Elisete");
        if (newStart == null) {
            email.setText(emailTemplate.rescheduledText(appointment, previousStart, reason, confirmUrl, cancelUrl, expiresAt));
            email.setHtml(emailTemplate.rescheduledHtml(appointment, previousStart, reason, confirmUrl, cancelUrl, expiresAt));
        } else {
            email.setText(emailTemplate.rescheduledText(appointment, previousStart, newStart, reason, confirmUrl, cancelUrl, expiresAt));
            email.setHtml(emailTemplate.rescheduledHtml(appointment, previousStart, newStart, reason, confirmUrl, cancelUrl, expiresAt));
        }

        return emailService.sendEmail(email).getStatusEmail() == StatusEmail.SENT;
    }

    private String actionUrl(AppointmentToken token) {
        return UriComponentsBuilder.fromUriString(frontendUrl)
                .path(ACTION_PATH)
                .queryParam("token", token.value())
                .build()
                .toUriString();
    }

    private static boolean hasEmail(Appointment appointment) {
        String to = appointment.getClient() == null ? null : appointment.getClient().getEmail();
        if (to == null || to.isBlank()) {
            log.debug("Agendamento {} sem e-mail do cliente; notificação não enviada.", appointment.getReservationCode());
            return false;
        }
        return true;
    }
}

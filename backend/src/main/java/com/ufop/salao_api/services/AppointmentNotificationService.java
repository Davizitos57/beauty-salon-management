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

import java.util.List;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class AppointmentNotificationService {

    /** Rota do React que recebe o token e mostra a tela de confirmar/cancelar. */
    static final String ACTION_PATH = "/agendamento/acao";

    private final EmailService emailService;
    private final AppointmentEmailTemplate emailTemplate;
    private final AppointmentTokenService tokenService;
    private final String frontendUrl;

    public AppointmentNotificationService(EmailService emailService,
                                          AppointmentEmailTemplate emailTemplate,
                                          AppointmentTokenService tokenService,
                                          @Value("${app.frontend-url}") String frontendUrl) {
        this.emailService = emailService;
        this.emailTemplate = emailTemplate;
        this.tokenService = tokenService;
        this.frontendUrl = frontendUrl;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendCreated(Appointment appointment, List<AppointmentItem> itens) {
        if (!hasEmail(appointment)) {
            return;
        }
        String destinatario = appointment.getClient().getEmail();

        if (destinatario == null || destinatario.isBlank()) {
            return;
        }
        Email email = new Email();
        email.setEmailTo(destinatario);
        email.setSubject("Agendamento realizado - Salão da Elisete");
        email.setText(emailTemplate.createdText(appointment, itens));
        email.setHtml(emailTemplate.createdHtml(appointment, itens));

        emailService.sendEmail(email);
    }

    /**
     * Lembrete enviado 24h antes, com os botões de confirmar e cancelar.
     *
     * @return {@code true} se o e-mail foi enviado com sucesso
     */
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

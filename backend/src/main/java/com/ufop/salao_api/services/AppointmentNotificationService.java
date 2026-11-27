package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.services.templates.AppointmentEmailTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentNotificationService {

    private final EmailService emailService;
    private final AppointmentEmailTemplate emailTemplate;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendConfirmation(Appointment appointment, List<AppointmentItem> itens) {

        String destinatario = appointment.getClient().getEmail();

        if (destinatario == null || destinatario.isBlank()) {
            return;
        }

        Email email = new Email();
        email.setEmailTo(destinatario);
        email.setSubject("Agendamento confirmado - Salão da Elisete");
        email.setText(emailTemplate.confirmation(appointment, itens));
        emailService.sendEmail(email);
    }
}
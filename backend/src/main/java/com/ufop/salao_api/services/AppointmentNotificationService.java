package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Email;
import com.ufop.salao_api.services.templates.AppointmentEmailTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AppointmentNotificationService {

    private final EmailService emailService;
    private final AppointmentEmailTemplate emailTemplate;

    public void sendConfirmation(Appointment appointment) {

        Email email = new Email();

        email.setEmailTo(appointment.getClient().getEmail());
        email.setSubject(
                "Agendamento confirmado - Salão da Elisete"
        );
        email.setText(
                emailTemplate.confirmation(appointment)
        );

        emailService.sendEmail(email);
    }
}
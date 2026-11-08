package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.Client;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

@Component
public class AppointmentEmailTemplate {

    public String confirmation(Appointment appointment) {

        Client client = appointment.getClient();

        DateTimeFormatter dateFormatter =
                DateTimeFormatter.ofPattern("dd/MM/yyyy");

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("HH:mm");

        return """
                Olá, %s! Tudo bem?
                
                Seu agendamento foi realizado com sucesso!
                Ficamos felizes em receber você no Salão da Elisete.
                
                Confira os detalhes do seu agendamento:
                
                Código da reserva: %s
                Serviço: %s
                Profissional: %s
                Data: %s
                Horário: %s às %s
                
                ORIENTAÇÕES IMPORTANTES:
                
                Caso precise cancelar ou alterar seu horário,
                entre em contato conosco com antecedência,
                informando o código da sua reserva.
                
                Agradecemos pela preferência e esperamos você!
                
                Atenciosamente,
                Equipe Salão da Elisete
                """.formatted(
                client.getName(),
                appointment.getReservationCode(),
                appointment.getService().getName(),
                appointment.getProfessional().getName(),
                appointment.getDate().format(dateFormatter),
                appointment.getStartDateTime().format(timeFormatter),
                appointment.getEndDateTime().format(timeFormatter)
        );
    }
}
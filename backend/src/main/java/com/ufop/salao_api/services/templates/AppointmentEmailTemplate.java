package com.ufop.salao_api.services.templates;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Client;
import org.springframework.stereotype.Component;

import java.util.List;

import java.time.format.DateTimeFormatter;

@Component
public class AppointmentEmailTemplate {

    public String confirmation(Appointment appointment, List<AppointmentItem> itens) {
        if (itens == null || itens.isEmpty()) {
                throw new IllegalArgumentException("O agendamento deve possuir pelo menos um serviço");
        }

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        StringBuilder detalhes = new StringBuilder();
        for (int i = 0; i < itens.size(); i++) {
                AppointmentItem item = itens.get(i);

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

                        %s
                        ORIENTAÇÕES IMPORTANTES:

                        Caso precise cancelar ou alterar seu horário,
                        entre em contato conosco com antecedência,
                        informando o código da sua reserva.

                        Agradecemos pela preferência e esperamos você!

                        Atenciosamente,
                        Equipe Salão da Elisete
                        """.formatted(
                        appointment.getClient().getName(),
                        appointment.getReservationCode(),
                        detalhes.toString()
                );
        }

}

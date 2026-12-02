package com.ufop.salao_api.controllers.payloads.dashboard;

import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.services.AppointmentSchedule;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Item da "Agenda de Hoje" do dashboard: um agendamento, que pode ter vários serviços.
 *
 * @param startTime        início do primeiro serviço
 * @param endTime          término do último serviço
 * @param durationMinutes  soma das durações previstas dos serviços
 * @param serviceName      nomes dos serviços, separados por vírgula
 * @param professionalName nomes dos profissionais (sem repetição), separados por vírgula
 * @param items            os serviços, ordenados por horário
 */
public record DashboardAppointmentItem(
        UUID id,
        String reservationCode,
        LocalTime startTime,
        LocalTime endTime,
        Integer durationMinutes,
        String clientName,
        String serviceName,
        String professionalName,
        AppointmentStatus status,
        List<Service> items
) {

    public record Service(
            UUID id,
            String serviceName,
            String professionalName,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime,
            Integer durationMinutes,
            AppointmentItemStatus status
    ) {
        static Service from(AppointmentItem item) {
            return new Service(
                    item.getId(),
                    item.getService() == null ? null : item.getService().getName(),
                    item.getProfessional() == null ? null : item.getProfessional().getName(),
                    item.getStartDateTime(),
                    item.getEndDateTime(),
                    item.getPlannedDuration(),
                    item.getStatus()
            );
        }
    }

    public static DashboardAppointmentItem from(Appointment a) {
        List<Service> services = AppointmentSchedule.sortedItems(a).stream()
                .map(Service::from)
                .toList();

        return new DashboardAppointmentItem(
                a.getId(),
                a.getReservationCode(),
                AppointmentSchedule.firstStart(a).toLocalTime(),
                AppointmentSchedule.lastEnd(a).toLocalTime(),
                services.stream().map(Service::durationMinutes).filter(Objects::nonNull)
                        .reduce(Integer::sum).orElse(null),
                a.getClient() == null ? null : a.getClient().getName(),
                joinDistinct(services.stream().map(Service::serviceName).toList()),
                joinDistinct(services.stream().map(Service::professionalName).toList()),
                a.getStatus(),
                services
        );
    }

    private static String joinDistinct(List<String> names) {
        return names.stream().filter(Objects::nonNull).distinct().collect(Collectors.joining(", "));
    }
}

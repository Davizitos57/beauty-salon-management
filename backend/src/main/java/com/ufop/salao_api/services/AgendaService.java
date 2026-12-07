package com.ufop.salao_api.services;

import java.util.HashSet;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaAppointment;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaDay;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaResponse;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaSummary;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaView;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.repositories.AppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AgendaService {

    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    public AgendaService(AppointmentRepository appointmentRepository, Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AgendaResponse getAgenda(AgendaView view, LocalDate date, Collection<AppointmentStatus> statuses,
                                    UUID professionalId) {
        return build(view, date, statuses, professionalId, null);
    }

    /** Agenda de uma profissional: só os serviços, horários e valores dela. */
    @Transactional(readOnly = true)
    public AgendaResponse getProfessionalAgenda(AgendaView view, LocalDate date,
                                                Collection<AppointmentStatus> statuses, UUID professionalId) {
        return build(view, date, statuses, null, professionalId);
    }

    private AgendaResponse build(AgendaView view, LocalDate date, Collection<AppointmentStatus> statuses,
                                 UUID professionalFilter, UUID scope) {
        AgendaView resolvedView = view != null ? view : AgendaView.DAILY;
        LocalDate reference = date != null ? date : LocalDate.now(clock);
        LocalDate start = resolvedView == AgendaView.WEEKLY
                ? reference.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                : reference;
        LocalDate end = resolvedView == AgendaView.WEEKLY
                ? reference.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                : reference;

        Set<AppointmentStatus> filter = statuses == null || statuses.isEmpty()
                ? EnumSet.noneOf(AppointmentStatus.class)
                : EnumSet.copyOf(statuses);
        Set<AppointmentStatus> visible = filter.isEmpty()
                ? EnumSet.complementOf(EnumSet.of(AppointmentStatus.DENIED))
                : filter;

        Set<UUID> shared = new HashSet<>();
        List<Appointment> found;
        if (scope == null) {
            found = appointmentRepository
                    .findByFirstStartInRange(start.atStartOfDay(), end.plusDays(1).atStartOfDay()).stream()
                    .filter(a -> !a.getItems().isEmpty())
                    .filter(a -> professionalFilter == null || a.getItems().stream().anyMatch(i ->
                            i.getProfessional() != null && professionalFilter.equals(i.getProfessional().getId())))
                    .toList();
        } else {
            found = appointmentRepository
                    .findByProfessionalItemInRange(scope, start.atStartOfDay(), end.plusDays(1).atStartOfDay())
                    .stream()
                    .peek(a -> {
                        if (ProfessionalView.isShared(a, scope)) {
                            shared.add(a.getId());
                        }
                    })
                    .map(a -> ProfessionalView.of(a, scope))
                    .toList();
        }
        Map<LocalDate, List<Appointment>> byDay = found.stream()
                .collect(Collectors.groupingBy(a -> AppointmentSchedule.firstStart(a).toLocalDate()));

        List<AgendaDay> days = start.datesUntil(end.plusDays(1))
                .map(day -> {
                    List<Appointment> ofDay = byDay.getOrDefault(day, List.of());
                    List<AgendaAppointment> listed = ofDay.stream()
                            .filter(a -> visible.contains(a.getStatus()))
                            .sorted(Comparator.comparing(AppointmentSchedule::firstStart))
                            .map(a -> AgendaAppointment.from(a, shared.contains(a.getId())))
                            .toList();
                    return new AgendaDay(day, AgendaSummary.of(ofDay), listed);
                })
                .toList();

        List<AppointmentStatus> orderedFilter = Arrays.stream(AppointmentStatus.values())
                .filter(filter::contains)
                .toList();

        return new AgendaResponse(resolvedView, reference, start, end, orderedFilter,
                AgendaSummary.of(found), days);
    }
}

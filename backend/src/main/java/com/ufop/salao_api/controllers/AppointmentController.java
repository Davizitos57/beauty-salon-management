package com.ufop.salao_api.controllers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import com.ufop.salao_api.services.CurrentUser;
import com.ufop.salao_api.services.ProfessionalView;
import com.ufop.salao_api.services.AppointmentNotificationService;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.AppointmentItemRepository;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.controllers.payloads.appointment.HistoryEntry;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentItemRequest;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaResponse;
import com.ufop.salao_api.controllers.payloads.agenda.AgendaView;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRescheduleRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentResponse;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentStatusRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentHistory;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.services.AgendaService;
import com.ufop.salao_api.services.AppointmentHistoryService;
import com.ufop.salao_api.services.AppointmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentHistoryService appointmentHistoryService;
    private final AgendaService agendaService;
    private final AppointmentNotificationService notificationService;
    private final CurrentUser currentUser;
    private final AppointmentItemRepository itemRepository;
    private final ProfessionalServiceRepository professionalServiceRepository;

    public AppointmentController(AppointmentService appointmentService, AppointmentHistoryService appointmentHistoryService,
            AgendaService agendaService, AppointmentNotificationService notificationService, CurrentUser currentUser,
            AppointmentItemRepository itemRepository, ProfessionalServiceRepository professionalServiceRepository) {
        this.appointmentService = appointmentService;
        this.appointmentHistoryService = appointmentHistoryService;
        this.agendaService = agendaService;
        this.notificationService = notificationService;
        this.currentUser = currentUser;
        this.itemRepository = itemRepository;
        this.professionalServiceRepository = professionalServiceRepository;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> criarAgendamento(@Valid @RequestBody AppointmentRequest request,
            Authentication authentication) {
        AppointmentRequest allowed = currentUser.professional(authentication)
                .map(professional -> restrictTo(professional, request))
                .orElse(request);
        Appointment appointment = appointmentService.createAppointment(allowed);
        return ResponseEntity.status(HttpStatus.CREATED).body(AppointmentResponse.from(appointment));
    }

    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> verHorariosLivres(
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(required = false) List<UUID> serviceIds,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) UUID professionalId) {
        List<UUID> ids = new ArrayList<>();
        if (serviceIds != null) {
            ids.addAll(serviceIds);
        }
        if (serviceId != null && !ids.contains(serviceId)) {
            ids.add(0, serviceId);
        }
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos um serviço");
        }
        if (ids.size() == 1) {
            return ResponseEntity.ok(appointmentService.getAvailableTimes(ids.get(0), date, professionalId));
        }
        return ResponseEntity.ok(appointmentService.getAvailableTimes(ids, date, professionalId));
    }

    /**
     * Horários de início em que o agendamento (ou a parte da profissional) pode ser remarcado no dia.
     */
    @GetMapping("/{id}/reschedule-availability")
    public ResponseEntity<AvailabilityResponse> verHorariosParaReagendar(@PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication) {
        Optional<Professional> professional = ownerOf(id, authentication);
        return ResponseEntity.ok(professional.isPresent()
                ? appointmentService.getRescheduleAvailability(id, date, professional.get().getId())
                : appointmentService.getRescheduleAvailability(id, date));
    }

    @GetMapping("/agenda")
    public ResponseEntity<AgendaResponse> buscarAgenda(
            @RequestParam(defaultValue = "DAILY") AgendaView view,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "status", required = false) List<AppointmentStatus> statuses,
            @RequestParam(required = false) UUID professionalId,
            Authentication authentication) {
        Optional<Professional> professional = currentUser.professional(authentication);
        return ResponseEntity.ok(professional.isPresent()
                ? agendaService.getProfessionalAgenda(view, date, statuses, professional.get().getId())
                : agendaService.getAgenda(view, date, statuses, professionalId));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<?>> buscarHistorico(@PathVariable UUID id, Authentication authentication) {
        Optional<Professional> professional = ownerOf(id, authentication);
        List<AppointmentHistory> history = appointmentHistoryService.buscarPorAgendamento(id);
        return ResponseEntity.ok(professional.isPresent()
                ? history.stream().map(HistoryEntry::from).toList()
                : history);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AppointmentResponse> atualizarStatus(@PathVariable UUID id,
            @RequestBody AppointmentStatusRequest request, Authentication authentication) {
        Optional<Professional> professional = ownerOf(id, authentication);
        AppointmentService.StatusChange change = professional.isPresent()
                ? appointmentService.changeStatusOfProfessional(id, professional.get(), request.status())
                : appointmentService.changeStatus(id, request.status());

        // o e-mail sai depois da transação, e a resposta diz se a cliente foi avisada
        Boolean notified = change.canceledItems().isEmpty() ? null : notifyCancellation(change);
        return ResponseEntity.ok(responseFor(change.appointment(), professional).withClientNotified(notified));
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentResponse> reagendar(@PathVariable UUID id,
            @Valid @RequestBody AppointmentRescheduleRequest request, Authentication authentication) {
        Optional<Professional> professional = ownerOf(id, authentication);
        Appointment reagendado = professional.isPresent()
                ? appointmentService.rescheduleOfProfessional(id, professional.get(), request.date(),
                        request.startTime(), request.reason())
                : appointmentService.rescheduleAppointment(id, request.date(), request.startTime(), request.reason());
        return ResponseEntity.ok(responseFor(reagendado, professional));
    }

    /** Para profissional, exige que ela tenha serviço no agendamento (404 para não revelar os demais). */
    private Optional<Professional> ownerOf(UUID appointmentId, Authentication authentication) {
        Optional<Professional> professional = currentUser.professional(authentication);
        professional.ifPresent(p -> {
            if (!itemRepository.existsByAppointmentIdAndProfessionalId(appointmentId, p.getId())) {
                throw new RecursoNaoEncontradoException("Agendamento não encontrado");
            }
        });
        return professional;
    }

    private static AppointmentResponse responseFor(Appointment appointment, Optional<Professional> professional) {
        return AppointmentResponse.from(professional
                .map(p -> ProfessionalView.of(appointment, p.getId()))
                .orElse(appointment));
    }

    private boolean notifyCancellation(AppointmentService.StatusChange change) {
        try {
            return notificationService.sendCanceled(change.appointment(), change.canceledItems());
        } catch (RuntimeException e) {
            log.error("Falha ao avisar o cancelamento do agendamento {}", change.appointment().getId(), e);
            return false;
        }
    }

    /** Profissional só agenda os serviços que atende, e sempre para ela mesma. */
    private AppointmentRequest restrictTo(Professional professional, AppointmentRequest request) {
        Set<UUID> ownServices = professionalServiceRepository.findByProfessionalId(professional.getId()).stream()
                .map(link -> link.getService().getId())
                .collect(Collectors.toSet());
        List<AppointmentItemRequest> items = request.items().stream()
                .map(item -> {
                    boolean otherProfessional = item.professionalId() != null
                            && !item.professionalId().equals(professional.getId());
                    if (otherProfessional || !ownServices.contains(item.serviceId())) {
                        throw new AccessDeniedException("Serviço fora da sua área");
                    }
                    return new AppointmentItemRequest(item.serviceId(), professional.getId(), item.date(),
                            item.startTime(), item.observation());
                })
                .toList();
        return new AppointmentRequest(request.client(), request.observations(), items);
    }
}

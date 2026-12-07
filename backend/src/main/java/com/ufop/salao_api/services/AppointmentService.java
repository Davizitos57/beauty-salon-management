package com.ufop.salao_api.services;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ufop.salao_api.controllers.payloads.appointment.AppointmentItemRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AppointmentRequest;
import com.ufop.salao_api.controllers.payloads.appointment.AvailabilityResponse;
import com.ufop.salao_api.entities.Appointment;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.ProfessionalService;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.Schedule;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.entities.enums.AppointmentStatus;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.AppointmentItemRepository;
import com.ufop.salao_api.repositories.AppointmentRepository;
import com.ufop.salao_api.repositories.ProfessionalRepository;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.repositories.ScheduleRepository;
import com.ufop.salao_api.repositories.ServiceRepository;
import com.ufop.salao_api.repositories.BusinessHoursRepository;

@Service
public class AppointmentService {

    private final AppointmentRepository repository;
    private final AppointmentItemRepository appointmentItemRepository;
    private final ClientService clientService;
    private final ServiceRepository serviceRepository;
    private final ProfessionalServiceRepository professionalServiceRepository;
    private final ProfessionalRepository professionalRepository;
    private final ScheduleRepository scheduleRepository;
    private final AppointmentHistoryService appointmentHistoryService;
    private final AppointmentNotificationService appointmentNotificationService;
    private final ReviewRequestService reviewRequestService;
    private final BusinessHoursRepository businessHoursRepository;
    private final Clock clock;

    public AppointmentService(AppointmentRepository repository,
            AppointmentItemRepository appointmentItemRepository,
            ClientService clientService,
            ServiceRepository serviceRepository,
            ProfessionalServiceRepository professionalServiceRepository,
            ProfessionalRepository professionalRepository,
            ScheduleRepository scheduleRepository,
            AppointmentHistoryService appointmentHistoryService,
            AppointmentNotificationService appointmentNotificationService,
            ReviewRequestService reviewRequestService,
            BusinessHoursRepository businessHoursRepository,
            Clock clock) {
        this.repository = repository;
        this.appointmentItemRepository = appointmentItemRepository;
        this.clientService = clientService;
        this.serviceRepository = serviceRepository;
        this.professionalServiceRepository = professionalServiceRepository;
        this.professionalRepository = professionalRepository;
        this.scheduleRepository = scheduleRepository;
        this.appointmentHistoryService = appointmentHistoryService;
        this.appointmentNotificationService = appointmentNotificationService;
        this.reviewRequestService = reviewRequestService;
        this.businessHoursRepository = businessHoursRepository;
        this.clock = clock;
    }

    public static final int MAX_SERVICES_PER_APPOINTMENT = 5;

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);
    private record Expediente(LocalTime inicio, LocalTime fim) {}

    @Transactional
    public Appointment createAppointment(AppointmentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Os dados do agendamento são obrigatórios");
        }
        if (request.client() == null) {
            throw new IllegalArgumentException("O cliente deve ser informado");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("O agendamento deve possuir pelo menos um serviço");
        }

    Client client = clientService.findOrCreateClient(request.client());

    Appointment appointment = new Appointment();
    appointment.setClient(client);
    appointment.setReservationCode(ReservationCodeGenerator.generate());
    appointment.setGeneralObservation(request.observations());

    List<AppointmentItem> itens = prepararItens(
        appointment,
        request.items()
    );

    Appointment savedAppointment = repository.save(appointment);

    List<AppointmentItem> itensSalvos =
        appointmentItemRepository.saveAll(itens);

    savedAppointment.setItems(itensSalvos);

    appointmentHistoryService.registrarCriacao(
        savedAppointment,
        itensSalvos
    );

    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    appointmentNotificationService.sendCreated(
                        savedAppointment,
                        itensSalvos
                    );
                } 
                catch (Exception ex) {
                    log.error(
                        "Falha na confirmação do agendamento {}",
                        savedAppointment.getId(),
                        ex
                    );
                }
            }
        }
    );

    return savedAppointment;
}

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailableTimes(UUID serviceId, LocalDate date) {
        return getAvailableTimes(serviceId, date, null);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailableTimes(UUID serviceId, LocalDate date, UUID professionalId) {
        SalonService service = serviceRepository.findById(serviceId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));

        if (!service.isActive()) {
            throw new IllegalArgumentException("Serviço inativo");
        }

        if (service.getDuration() == null || service.getDuration() <= 0) {
            throw new IllegalArgumentException("Duração do serviço inválida");
        }

        int durationMinutes = service.getDuration();
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        LocalDateTime now = LocalDateTime.now(clock);

        List<ProfessionalService> professionalServices = professionalServiceRepository.findByServiceId(serviceId);
        List<LocalTime> availableTimes = new ArrayList<>();

        for (ProfessionalService professionalService : professionalServices) {
            Professional professional = professionalService.getProfessional();

            if (professional == null || !professional.isActive()) {
                continue;
            }

            UUID currentProfessionalId = professional.getId();

            if (professionalId != null && !professionalId.equals(currentProfessionalId)) {
                continue;
            }

            for (Expediente expediente : horariosEfetivos(currentProfessionalId, dayOfWeek)) {
                LocalDateTime current = date.atTime(expediente.inicio());
                LocalDateTime end = date.atTime(expediente.fim());

                while (!current.plusMinutes(durationMinutes).isAfter(end)) {
                    LocalDateTime appointmentEnd = current.plusMinutes(durationMinutes);
                    boolean hasConflict = hasAppointmentConflict(currentProfessionalId, current, appointmentEnd, null);

                    if (current.isAfter(now) && !hasConflict) {
                        availableTimes.add(current.toLocalTime());
                    }

                    current = current.plusMinutes(durationMinutes);
                }
            }
        }

        availableTimes = availableTimes.stream().distinct().sorted().toList();
        return new AvailabilityResponse(date, serviceId, durationMinutes, availableTimes);
    }

    private AppointmentItem montarItem(Appointment appointment, AppointmentItemRequest request, List<AppointmentItem> itensPreparados) {
        if (request == null || request.serviceId() == null || request.date() == null || request.startTime() == null) {
            throw new IllegalArgumentException("Dados obrigatórios do item não informados");
        }

        SalonService service = serviceRepository.findById(request.serviceId())
            .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));

        if (!service.isActive()) {
            throw new IllegalArgumentException("Serviço ou profissional inativo");
        }

        Professional professional = null;
        if (request.professionalId() != null) {
            professional = professionalRepository.findById(request.professionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrado"));

            if (!professional.isActive()) {
                throw new IllegalArgumentException("Serviço ou profissional inativo");
            }

            UUID professionalId = professional.getId();
            boolean habilitado = professionalServiceRepository.findByServiceId(service.getId()).stream()
                .anyMatch(ps -> ps.getProfessional() != null && ps.getProfessional().getId().equals(professionalId));

            if (!habilitado) {
                throw new IllegalArgumentException("Profissional não habilitado para este serviço");
            }
        }

        if (service.getDuration() == null || service.getDuration() <= 0 || service.getPrice() == null || service.getPrice().signum() < 0) {
            throw new IllegalArgumentException("Preço ou duração do serviço inválidos");
        }

        LocalDateTime inicio = LocalDateTime.of(request.date(),request.startTime());
        LocalDateTime fim = inicio.plusMinutes(service.getDuration());

        if (professional == null) {
            professional = escolherProfissional(service, inicio, fim, itensPreparados);
        }

        AppointmentItem item = new AppointmentItem();

        item.setAppointment(appointment);
        item.setService(service);
        item.setProfessional(professional);
        item.setStartDateTime(inicio);
        item.setEndDateTime(fim);
        item.setPlannedDuration(service.getDuration());
        item.setAppliedPrice(service.getPrice());
        item.setObservation(request.observation());

        return item;
    }

    private Professional escolherProfissional(SalonService service, LocalDateTime inicio, LocalDateTime fim,
                                              List<AppointmentItem> itensPreparados) {
        return primeiroProfissionalLivre(service, inicio, fim, itensPreparados, null)
            .orElseThrow(() -> new IllegalArgumentException("Nenhum profissional disponível no horário solicitado"));
    }

    private Optional<Professional> primeiroProfissionalLivre(SalonService service, LocalDateTime inicio, LocalDateTime fim,
                                                             List<AppointmentItem> itensPreparados, UUID ignoredAppointmentId) {
        return professionalServiceRepository.findByServiceId(service.getId()).stream()
            .map(ProfessionalService::getProfessional)
            .filter(professional -> professional != null && professional.isActive())
            .sorted(Comparator.comparing(Professional::getName, String.CASE_INSENSITIVE_ORDER))
            .filter(professional -> profissionalLivre(professional.getId(), inicio, fim, itensPreparados, ignoredAppointmentId))
            .findFirst();
    }

    private Optional<Professional> profissionalSeLivre(UUID professionalId, SalonService service, LocalDateTime inicio,
                                                       LocalDateTime fim, List<AppointmentItem> itensPreparados) {
        return professionalServiceRepository.findByServiceId(service.getId()).stream()
            .map(ProfessionalService::getProfessional)
            .filter(p -> p != null && p.isActive() && professionalId.equals(p.getId()))
            .filter(p -> profissionalLivre(professionalId, inicio, fim, itensPreparados, null))
            .findFirst();
    }

    private boolean profissionalLivre(UUID professionalId, LocalDateTime inicio, LocalDateTime fim,
                                      List<AppointmentItem> itensPreparados, UUID ignoredAppointmentId) {
        return dentroDoExpediente(professionalId, inicio, fim)
            && !hasAppointmentConflict(professionalId, inicio, fim, ignoredAppointmentId)
            && !sobrepoeItemDaReserva(professionalId, inicio, fim, itensPreparados);
    }

    private boolean dentroDoExpediente(UUID professionalId, LocalDateTime inicio, LocalDateTime fim) {
        if (!inicio.toLocalDate().equals(fim.toLocalDate()) || !fim.isAfter(inicio)) {
            return false;
        }
        return horariosEfetivos(professionalId, inicio.getDayOfWeek()).stream()
            .anyMatch(expediente -> !inicio.toLocalTime().isBefore(expediente.inicio()) && !fim.toLocalTime().isAfter(expediente.fim())
        );
    }

    private boolean sobrepoeItemDaReserva(UUID professionalId, LocalDateTime inicio, LocalDateTime fim,
                                          List<AppointmentItem> itensPreparados) {
        return itensPreparados.stream().anyMatch(outro ->
            outro.getProfessional().getId().equals(professionalId)
                && outro.getStartDateTime().isBefore(fim) && outro.getEndDateTime().isAfter(inicio));
    }

    private void validarDisponibilidadeItem(AppointmentItem item, List<AppointmentItem> itensPreparados, UUID ignoredAppointmentId) {
        motivoIndisponivel(item.getProfessional().getId(), item.getStartDateTime(), item.getEndDateTime(),
            itensPreparados, ignoredAppointmentId)
            .ifPresent(motivo -> {
                throw new IllegalArgumentException(motivo);
            });
    }

    private Optional<String> motivoIndisponivel(UUID professionalId, LocalDateTime inicio, LocalDateTime fim,
                                                List<AppointmentItem> itensPreparados, UUID ignoredAppointmentId) {
        if (!inicio.isAfter(LocalDateTime.now(clock))) {
            return Optional.of("O agendamento deve ser realizado para uma data futura");
        }

        if (!fim.isAfter(inicio) || !inicio.toLocalDate().equals(fim.toLocalDate())) {
            return Optional.of("Intervalo de atendimento inválido");
        }

        if (!dentroDoExpediente(professionalId, inicio, fim)) {
            return Optional.of("Profissional indisponível no horário solicitado");
        }

        if (hasAppointmentConflict(professionalId, inicio, fim, ignoredAppointmentId)) {
            return Optional.of("Já existe um agendamento neste horário");
        }

        if (sobrepoeItemDaReserva(professionalId, inicio, fim, itensPreparados)) {
            return Optional.of("Existem serviços conflitantes na mesma reserva");
        }

        return Optional.empty();
    }

    private List<AppointmentItem> prepararItens(Appointment appointment,List<AppointmentItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("O agendamento deve possuir pelo menos um serviço");
        }

        if (requests.size() > MAX_SERVICES_PER_APPOINTMENT) {
            throw new IllegalArgumentException("Selecione no máximo " + MAX_SERVICES_PER_APPOINTMENT + " serviços");
        }

        List<AppointmentItem> itensPreparados = new ArrayList<>();

        for (AppointmentItemRequest request : requests) {
            AppointmentItem item = montarItem(appointment, request, itensPreparados);
            validarDisponibilidadeItem(item, itensPreparados, null);
            itensPreparados.add(item);
        }

        return itensPreparados;
    }

    private boolean hasAppointmentConflict(UUID professionalId, LocalDateTime start, LocalDateTime end, UUID ignoredAppointmentId) {
        if (ignoredAppointmentId == null) {
            return appointmentItemRepository.existsByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndStatusNot(professionalId, end, start,
                AppointmentItemStatus.CANCELED);
        }
        return appointmentItemRepository.existsByProfessionalIdAndStartDateTimeLessThanAndEndDateTimeGreaterThanAndStatusNotAndAppointmentIdNot(professionalId, end, start,
            AppointmentItemStatus.CANCELED, ignoredAppointmentId);
    }

    private record ReagendamentoPossivel(Appointment appointment, List<AppointmentItem> todos,
                                         List<AppointmentItem> ativos, LocalDateTime inicioAnterior) {
    }

    private ReagendamentoPossivel carregarReagendamento(UUID id, Professional professional) {
        Appointment appointment = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));

        if (appointment.getStatus() == AppointmentStatus.DENIED) {
            throw new IllegalArgumentException(HORARIO_CANCELADO);
        }
        if (appointment.getStatus() == AppointmentStatus.CONCLUDED) {
            throw new IllegalArgumentException("Não é possível reagendar um agendamento finalizado");
        }

        List<AppointmentItem> itens = appointmentItemRepository.findByAppointmentId(id);
        if (itens.isEmpty()) {
            throw new IllegalStateException("O agendamento não possui serviços associados");
        }
        List<AppointmentItem> ativos = itensAlteraveis(professional == null ? itens : itensDe(itens, professional));

        LocalDateTime inicioAnterior = AppointmentSchedule.sortedItems(ativos).get(0).getStartDateTime();
        if (!inicioAnterior.isAfter(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("Só é possível reagendar agendamentos futuros");
        }
        return new ReagendamentoPossivel(appointment, itens, ativos, inicioAnterior);
    }

    private static boolean divideComColegas(List<AppointmentItem> itens, Professional professional) {
        return professional != null && itens.stream().anyMatch(item ->
            !ProfessionalView.belongsTo(item, professional.getId())
                && item.getStatus() != AppointmentItemStatus.CANCELED);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getRescheduleAvailability(UUID appointmentId, LocalDate date) {
        return horariosParaReagendar(appointmentId, date, null);
    }

    /** Horários em que a profissional pode remarcar os próprios serviços. */
    @Transactional(readOnly = true)
    public AvailabilityResponse getRescheduleAvailability(UUID appointmentId, LocalDate date, UUID professionalId) {
        Professional professional = professionalRepository.findById(professionalId).orElse(null);
        if (professional == null) {
            professional = new Professional();
            professional.setId(professionalId);
        }
        return horariosParaReagendar(appointmentId, date, professional);
    }

    private AvailabilityResponse horariosParaReagendar(UUID appointmentId, LocalDate date, Professional solicitante) {
        ReagendamentoPossivel base = carregarReagendamento(appointmentId, solicitante);
        List<AppointmentItem> ordenados = AppointmentSchedule.sortedItems(base.ativos());
        AppointmentItem primeiro = ordenados.get(0);
        LocalDateTime fimDoBloco = ordenados.stream().map(AppointmentItem::getEndDateTime)
            .max(Comparator.naturalOrder()).orElseThrow();
        int duracaoTotal = (int) Duration.between(primeiro.getStartDateTime(), fimDoBloco).toMinutes();

        List<LocalTime> disponiveis = new ArrayList<>();
        boolean outroDiaNaoPermitido = divideComColegas(base.todos(), solicitante)
            && !date.equals(base.inicioAnterior().toLocalDate());
        List<LocalDateTime> candidatos = outroDiaNaoPermitido
            ? List.of()
            : candidatosDe(List.of(primeiro.getProfessional().getId()), date, duracaoTotal);
        for (LocalDateTime candidato : candidatos) {
            if (candidato.equals(base.inicioAnterior()) || !blocoCabe(ordenados, candidato, appointmentId)) {
                continue;
            }
            disponiveis.add(candidato.toLocalTime());
        }

        List<UUID> servicos = ordenados.stream().map(item -> item.getService().getId()).toList();
        return new AvailabilityResponse(date, servicos.get(0), duracaoTotal, disponiveis, servicos);
    }

    private boolean blocoCabe(List<AppointmentItem> ordenados, LocalDateTime novoInicio, UUID ignoredAppointmentId) {
        Duration deslocamento = Duration.between(ordenados.get(0).getStartDateTime(), novoInicio);
        List<AppointmentItem> validados = new ArrayList<>();
        for (AppointmentItem item : ordenados) {
            AppointmentItem copia = new AppointmentItem();
            copia.setProfessional(item.getProfessional());
            copia.setStartDateTime(item.getStartDateTime().plus(deslocamento));
            copia.setEndDateTime(item.getEndDateTime().plus(deslocamento));
            if (motivoIndisponivel(copia.getProfessional().getId(), copia.getStartDateTime(), copia.getEndDateTime(),
                validados, ignoredAppointmentId).isPresent()) {
                return false;
            }
            validados.add(copia);
        }
        return true;
    }

    private List<LocalDateTime> candidatosDe(List<UUID> professionalIds, LocalDate date, int passoMinutos) {
        if (passoMinutos <= 0) {
            throw new IllegalArgumentException("O intervalo entre horários deve ser positivo.");
        }
        TreeSet<LocalDateTime> candidatos = new TreeSet<>();
        for (UUID professionalId : professionalIds) {
            for (Expediente expediente : horariosEfetivos(professionalId, date.getDayOfWeek())) {
                LocalDateTime atual = date.atTime(expediente.inicio());
                LocalDateTime limite = date.atTime(expediente.fim());
                while (atual.isBefore(limite)) {
                    candidatos.add(atual);
                    atual = atual.plusMinutes(passoMinutos);
                }
            }
        }
        return List.copyOf(candidatos);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailableTimes(List<UUID> serviceIds, LocalDate date) {
        return getAvailableTimes(serviceIds, date, (UUID) null);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailableTimes(List<UUID> serviceIds, LocalDate date, UUID professionalId) {
        if (serviceIds == null || serviceIds.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos um serviço");
        }
        if (serviceIds.size() > MAX_SERVICES_PER_APPOINTMENT) {
            throw new IllegalArgumentException("Selecione no máximo " + MAX_SERVICES_PER_APPOINTMENT + " serviços");
        }
        if (new LinkedHashSet<>(serviceIds).size() != serviceIds.size()) {
            throw new IllegalArgumentException("Serviço repetido na mesma reserva");
        }

        List<SalonService> servicos = new ArrayList<>();
        for (UUID serviceId : serviceIds) {
            SalonService servico = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));
            if (!servico.isActive()) {
                throw new IllegalArgumentException("Serviço ou profissional inativo");
            }
            if (servico.getDuration() == null || servico.getDuration() <= 0) {
                throw new IllegalArgumentException("Preço ou duração do serviço inválidos");
            }
            servicos.add(servico);
        }

        if (servicos.size() == 1) {
            return getAvailableTimes(serviceIds.get(0), date, professionalId);
        }
        int duracaoTotal = servicos.stream().mapToInt(SalonService::getDuration).sum();
        List<UUID> primeirosProfissionais = professionalServiceRepository.findByServiceId(serviceIds.get(0)).stream()
            .map(ProfessionalService::getProfessional)
            .filter(professional -> professional != null && professional.isActive())
            .map(Professional::getId)
            .filter(id -> professionalId == null || professionalId.equals(id))
            .toList();
        LocalDateTime agora = LocalDateTime.now(clock);
        List<LocalTime> disponiveis = new ArrayList<>();
        for (LocalDateTime candidato : candidatosDe(primeirosProfissionais, date, duracaoTotal)) {
            if (candidato.isAfter(agora) && sequenciaCabe(servicos, candidato, professionalId)) {
                disponiveis.add(candidato.toLocalTime());
            }
        }
        return new AvailabilityResponse(date, serviceIds.get(0), duracaoTotal, disponiveis, List.copyOf(serviceIds));
    }

    private boolean sequenciaCabe(List<SalonService> servicos, LocalDateTime inicio, UUID professionalId) {
        List<AppointmentItem> alocados = new ArrayList<>();
        LocalDateTime cursor = inicio;
        for (SalonService servico : servicos) {
            LocalDateTime fim = cursor.plusMinutes(servico.getDuration());
            if (!fim.toLocalDate().equals(inicio.toLocalDate())) {
                return false;
            }
            Optional<Professional> profissional = professionalId == null
                ? primeiroProfissionalLivre(servico, cursor, fim, alocados, null)
                : profissionalSeLivre(professionalId, servico, cursor, fim, alocados);
            if (profissional.isEmpty()) {
                return false;
            }
            AppointmentItem item = new AppointmentItem();
            item.setProfessional(profissional.get());
            item.setStartDateTime(cursor);
            item.setEndDateTime(fim);
            alocados.add(item);
            cursor = fim;
        }
        return true;
    }

    @Transactional
    public Appointment rescheduleAppointment(UUID id, LocalDate newDate, LocalTime newTime, String reason) {
        return reagendar(id, null, newDate, newTime, reason);
    }

    /** Remarca só os serviços da profissional; os das colegas não mudam. */
    @Transactional
    public Appointment rescheduleOfProfessional(UUID id, Professional professional, LocalDate newDate,
                                                LocalTime newTime, String reason) {
        return reagendar(id, professional, newDate, newTime, reason);
    }

    private Appointment reagendar(UUID id, Professional professional, LocalDate newDate, LocalTime newTime,
                                  String reason) {
        if (newDate == null || newTime == null) {
            throw new IllegalArgumentException("A nova data e o novo horário são obrigatórios");
        }

        repository.lockById(id);
        ReagendamentoPossivel base = carregarReagendamento(id, professional);
        Appointment appointment = base.appointment();
        AppointmentStatus statusAnterior = appointment.getStatus();
        List<AppointmentItem> itens = base.todos();
        List<AppointmentItem> ativos = base.ativos();
        LocalDateTime inicioAnterior = base.inicioAnterior();

        LocalDateTime novoInicio = LocalDateTime.of(newDate, newTime);
        if (novoInicio.equals(inicioAnterior)) {
            throw new IllegalArgumentException("O novo horário é igual ao atual");
        }

        if (divideComColegas(itens, professional) && !newDate.equals(inicioAnterior.toLocalDate())) {
            throw new IllegalArgumentException(
                "Em atendimento com mais de uma profissional, o novo horário precisa ser no mesmo dia");
        }
        Duration deslocamento = Duration.between(inicioAnterior, novoInicio);
        List<AppointmentItem> validados = new ArrayList<>();
        for (AppointmentItem item : AppointmentSchedule.sortedItems(ativos)) {
            item.setStartDateTime(item.getStartDateTime().plus(deslocamento));
            item.setEndDateTime(item.getEndDateTime().plus(deslocamento));
            validarDisponibilidadeItem(item, validados, id);
            validados.add(item);
        }

        for (AppointmentItem item : ativos) {
            item.setStatus(AppointmentItemStatus.SCHEDULED);
        }
        appointmentItemRepository.saveAll(ativos);

        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        appointment.setReminderSentAt(null);
        appointment.setItems(itens);
        Appointment atualizado = repository.save(appointment);

        appointmentHistoryService.registrarReagendamento(atualizado, statusAnterior,
            inicioAnterior.toLocalDate(), inicioAnterior.toLocalTime(), newDate, newTime, reason);

        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        if (professional == null) {
                            appointmentNotificationService.sendRescheduled(atualizado, inicioAnterior, reason);
                        } else {
                            appointmentNotificationService.sendRescheduled(atualizado, inicioAnterior, novoInicio, reason);
                        }
                    } catch (Exception ex) {
                        log.error("Falha ao avisar o reagendamento do agendamento {}", atualizado.getId(), ex);
                    }
                }
            }
        );

        return atualizado;
    }

    private static final String HORARIO_CANCELADO = "Este horário já foi cancelado e não pode ser alterado";

    /** Resultado de uma mudança de status, com os serviços que ela cancelou. */
    public record StatusChange(Appointment appointment, List<AppointmentItem> canceledItems) {
    }

    /** Muda o status do agendamento inteiro (admin e links de e-mail da cliente). */
    @Transactional
    public Appointment updateAppointment(UUID id, AppointmentStatus novoStatus) {
        return changeStatus(id, novoStatus).appointment();
    }

    @Transactional
    public StatusChange changeStatus(UUID id, AppointmentStatus novoStatus) {
        Appointment appointment = carregarParaAlterar(id);
        if (novoStatus == null) {
            throw new IllegalArgumentException("O novo status é obrigatório");
        }

        AppointmentStatus statusAnterior = appointment.getStatus();
        if (statusAnterior == AppointmentStatus.DENIED) {
            throw new IllegalArgumentException(HORARIO_CANCELADO);
        }
        if (statusAnterior == novoStatus) {
            throw new IllegalArgumentException("O agendamento já possui este status");
        }
        if (statusAnterior == AppointmentStatus.CONCLUDED) {
            throw new IllegalArgumentException("Não é possível alterar um agendamento finalizado");
        }

        AppointmentItemStatus statusItem = statusDoItem(novoStatus);
        List<AppointmentItem> itens = appointmentItemRepository.findByAppointmentId(id);
        if (itens.isEmpty()) {
            throw new IllegalStateException("O agendamento não possui serviços associados");
        }

        List<AppointmentItem> afetados = itensAlteraveis(itens);
        afetados.forEach(item -> item.setStatus(statusItem));
        appointmentItemRepository.saveAll(afetados);

        // cancelar o restante de um atendimento com serviço já concluído o conclui
        boolean sobrouConcluido = novoStatus == AppointmentStatus.DENIED
                && itens.stream().anyMatch(item -> item.getStatus() == AppointmentItemStatus.CONCLUDED);
        appointment.setStatus(sobrouConcluido ? AppointmentStatus.CONCLUDED : novoStatus);
        appointment.setItems(itens);

        Appointment atualizado = repository.save(appointment);
        appointmentHistoryService.registrarMudancaStatus(atualizado, statusAnterior, atualizado.getStatus());
        pedirAvaliacaoSeConcluido(atualizado);

        return new StatusChange(atualizado, novoStatus == AppointmentStatus.DENIED ? afetados : List.of());
    }

    /** A profissional confirma, conclui ou cancela somente os próprios serviços. */
    @Transactional
    public StatusChange changeStatusOfProfessional(UUID id, Professional professional, AppointmentStatus novoStatus) {
        if (novoStatus != AppointmentStatus.CONFIRMED && novoStatus != AppointmentStatus.CONCLUDED
                && novoStatus != AppointmentStatus.DENIED) {
            throw new IllegalArgumentException("Só é possível confirmar, concluir ou cancelar");
        }

        Appointment appointment = carregarParaAlterar(id);
        List<AppointmentItem> itens = appointmentItemRepository.findByAppointmentId(id);
        List<AppointmentItem> afetados = itensAlteraveis(itensDe(itens, professional));
        AppointmentItemStatus statusItem = statusDoItem(novoStatus);

        if (afetados.stream().allMatch(item -> item.getStatus() == statusItem)) {
            throw new IllegalArgumentException("O horário já possui este status");
        }
        afetados.forEach(item -> item.setStatus(statusItem));
        appointmentItemRepository.saveAll(afetados);

        AppointmentStatus statusAnterior = appointment.getStatus();
        appointment.setStatus(AppointmentStatusRules.derive(statusAnterior, itens));
        appointment.setItems(itens);

        Appointment atualizado = repository.save(appointment);
        appointmentHistoryService.registrarAcaoDaProfissional(
                atualizado, statusAnterior, professional.getName(), statusItem);
        if (statusAnterior != AppointmentStatus.CONCLUDED) {
            pedirAvaliacaoSeConcluido(atualizado);
        }

        return new StatusChange(atualizado, novoStatus == AppointmentStatus.DENIED ? afetados : List.of());
    }

    private Appointment carregarParaAlterar(UUID id) {
        repository.lockById(id);
        return repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));
    }

    private static List<AppointmentItem> itensDe(List<AppointmentItem> itens, Professional professional) {
        List<AppointmentItem> proprios = itens.stream()
            .filter(item -> ProfessionalView.belongsTo(item, professional.getId()))
            .toList();
        if (proprios.isEmpty()) {
            throw new RecursoNaoEncontradoException("Agendamento não encontrado");
        }
        return proprios;
    }

    /** Trava: cancelado e concluído são definitivos. */
    private static List<AppointmentItem> itensAlteraveis(List<AppointmentItem> itens) {
        List<AppointmentItem> alteraveis = itens.stream()
            .filter(item -> item.getStatus() != AppointmentItemStatus.CANCELED
                && item.getStatus() != AppointmentItemStatus.CONCLUDED)
            .toList();
        if (alteraveis.isEmpty()) {
            boolean cancelado = itens.stream().allMatch(item -> item.getStatus() == AppointmentItemStatus.CANCELED);
            throw new IllegalArgumentException(cancelado
                ? HORARIO_CANCELADO
                : "Não é possível alterar um atendimento já concluído");
        }
        return alteraveis;
    }

    private static AppointmentItemStatus statusDoItem(AppointmentStatus status) {
        return switch (status) {
            case SCHEDULED, PENDING_CONFIRMATION -> AppointmentItemStatus.SCHEDULED;
            case CONFIRMED -> AppointmentItemStatus.CONFIRMED;
            case CONCLUDED -> AppointmentItemStatus.CONCLUDED;
            case DENIED -> AppointmentItemStatus.CANCELED;
            case RESCHEDULED -> throw new IllegalArgumentException(
                "O reagendamento exige a alteração dos horários dos serviços");
        };
    }

    private void pedirAvaliacaoSeConcluido(Appointment appointment) {
        if (appointment.getStatus() != AppointmentStatus.CONCLUDED) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    reviewRequestService.requestIfEligible(appointment.getId(), LocalDateTime.now(clock));
                } catch (Exception ex) {
                    log.error("Falha ao pedir avaliação do agendamento {}", appointment.getId(), ex);
                }
            }
        });
    }

    private List<Expediente> horariosEfetivos(UUID professionalId, DayOfWeek dayOfWeek) {
        var funcionamento = businessHoursRepository.findById(dayOfWeek).orElse(null);

        if (funcionamento == null || !funcionamento.isOpen() || funcionamento.getStartTime() == null || funcionamento.getEndTime() == null
            || !funcionamento.getStartTime().isBefore(funcionamento.getEndTime())) {
            return List.of();
        }

        List<Expediente> expedientes = new ArrayList<>();

        List<Schedule> schedules = scheduleRepository.findByProfessionalIdAndDayOfWeek(professionalId, dayOfWeek);
        for (Schedule schedule : schedules) {

            if (!schedule.isActive() || schedule.isBlocked() || schedule.getStartTime() == null || schedule.getEndTime() == null) {
                continue;
            }
            LocalTime inicio = schedule.getStartTime().isAfter(funcionamento.getStartTime()) ? schedule.getStartTime() : funcionamento.getStartTime();
            LocalTime fim = schedule.getEndTime().isBefore(funcionamento.getEndTime()) ? schedule.getEndTime() : funcionamento.getEndTime();

            if (inicio.isBefore(fim)) {
                expedientes.add(new Expediente(inicio, fim));
            }
        }

        return expedientes;
    }
}
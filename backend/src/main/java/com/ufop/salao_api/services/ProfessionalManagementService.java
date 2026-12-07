package com.ufop.salao_api.services;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ufop.salao_api.controllers.payloads.professional.ProfessionalRequest;
import com.ufop.salao_api.controllers.payloads.professional.ProfileRequest;
import com.ufop.salao_api.controllers.payloads.professional.ScheduleSlot;
import com.ufop.salao_api.entities.AppointmentItem;
import com.ufop.salao_api.entities.Professional;
import com.ufop.salao_api.entities.ProfessionalService;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.entities.Schedule;
import com.ufop.salao_api.entities.enums.AppointmentItemStatus;
import com.ufop.salao_api.exception.ConflictException;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.AppointmentItemRepository;
import com.ufop.salao_api.repositories.BusinessHoursRepository;
import com.ufop.salao_api.repositories.ProfessionalRepository;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.repositories.ScheduleRepository;
import com.ufop.salao_api.repositories.ServiceRepository;

@Service
public class ProfessionalManagementService {

    private static final int MIN_PASSWORD = 8;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final String FALLBACK_PASSWORD = "12345678";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");
    private static final Map<DayOfWeek, String> DAYS = Map.of(
            DayOfWeek.MONDAY, "Segunda-feira", DayOfWeek.TUESDAY, "Terça-feira",
            DayOfWeek.WEDNESDAY, "Quarta-feira", DayOfWeek.THURSDAY, "Quinta-feira",
            DayOfWeek.FRIDAY, "Sexta-feira", DayOfWeek.SATURDAY, "Sábado", DayOfWeek.SUNDAY, "Domingo");

    private final ProfessionalRepository professionalRepository;
    private final ProfessionalServiceRepository linkRepository;
    private final ServiceRepository serviceRepository;
    private final ScheduleRepository scheduleRepository;
    private final BusinessHoursRepository businessHoursRepository;
    private final AppointmentItemRepository itemRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String defaultPassword;

    public ProfessionalManagementService(ProfessionalRepository professionalRepository,
            ProfessionalServiceRepository linkRepository, ServiceRepository serviceRepository,
            ScheduleRepository scheduleRepository, BusinessHoursRepository businessHoursRepository,
            AppointmentItemRepository itemRepository, PasswordEncoder passwordEncoder, Clock clock,
            @Value("${app.professionals.default-password:}") String defaultPassword) {
        this.professionalRepository = professionalRepository;
        this.linkRepository = linkRepository;
        this.serviceRepository = serviceRepository;
        this.scheduleRepository = scheduleRepository;
        this.businessHoursRepository = businessHoursRepository;
        this.itemRepository = itemRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.defaultPassword = defaultPassword;
    }

    @Transactional(readOnly = true)
    public List<Professional> findAll() {
        return professionalRepository.findAll().stream()
                .sorted(Comparator.comparing(Professional::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional(readOnly = true)
    public Professional findById(UUID id) {
        return professionalRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrada"));
    }

    @Transactional(readOnly = true)
    public List<UUID> serviceIdsOf(UUID professionalId) {
        return linkRepository.findByProfessionalId(professionalId).stream()
                .map(link -> link.getService().getId())
                .toList();
    }

    @Transactional
    public Professional create(ProfessionalRequest request) {
        List<SalonService> services = servicesOf(request.serviceIds());

        Professional professional = new Professional();
        applyProfile(professional, request.name(), request.email(), request.cellphoneNumber());
        professional.setAdmin(request.admin());
        professional.setPassword(passwordEncoder.encode(resolveDefaultPassword()));
        professional.setMustChangePassword(true);

        Professional saved = professionalRepository.save(professional);
        services.forEach(service -> link(saved, service));
        return saved;
    }

    /** Edição pelo admin; a senha não é alterada por aqui. */
    @Transactional
    public Professional update(UUID id, ProfessionalRequest request, UUID actingId) {
        Professional professional = findById(id);
        if (id.equals(actingId) && professional.isAdmin() && !request.admin()) {
            throw new IllegalArgumentException("Não é possível retirar o seu próprio acesso de admin");
        }
        List<SalonService> services = servicesOf(request.serviceIds());
        applyProfile(professional, request.name(), request.email(), request.cellphoneNumber());
        professional.setAdmin(request.admin());
        Professional saved = professionalRepository.save(professional);
        replaceServices(saved, services);
        return saved;
    }

    @Transactional
    public Professional updateOwn(Professional professional, ProfileRequest request) {
        applyProfile(professional, request.name(), request.email(), request.cellphoneNumber());
        return professionalRepository.save(professional);
    }

    @Transactional
    public Professional setActive(UUID id, boolean active, UUID actingId) {
        Professional professional = findById(id);
        if (!active) {
            if (id.equals(actingId)) {
                throw new IllegalArgumentException("Não é possível desativar a própria conta");
            }
            List<AppointmentItem> future = itemRepository.findByProfessionalIdAndStartDateTimeAfterAndStatusIn(
                    id, LocalDateTime.now(clock),
                    List.of(AppointmentItemStatus.SCHEDULED, AppointmentItemStatus.CONFIRMED));
            if (!future.isEmpty()) {
                String when = future.stream()
                        .map(AppointmentItem::getStartDateTime)
                        .sorted()
                        .limit(5)
                        .map(WHEN::format)
                        .collect(Collectors.joining(", "));
                throw new ConflictException("Há " + future.size() + " horário(s) futuro(s) para reagendar ou cancelar antes: " + when);
            }
        }
        professional.setActive(active);
        return professionalRepository.save(professional);
    }

    @Transactional
    public void resetPassword(UUID id, UUID actingId) {
        if (id.equals(actingId)) {
            throw new IllegalArgumentException("Para a própria conta, use a troca de senha");
        }

        Professional professional = findById(id);
        professional.setPassword(passwordEncoder.encode(resolveDefaultPassword()));
        professional.setMustChangePassword(true);
        professionalRepository.save(professional);
    }
    
    @Transactional
    public void changeOwnPassword(Professional professional, String currentPassword, String newPassword) {
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, professional.getPassword())) {
            throw new IllegalArgumentException("A senha atual não confere");
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD
                || newPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("A nova senha deve ter entre 8 e 72 caracteres");
        }
        if (newPassword.equals(resolveDefaultPassword())) {
            throw new IllegalArgumentException("A nova senha não pode ser a senha padrão");
        }
        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("A nova senha deve ser diferente da atual");
        }
        professional.setPassword(passwordEncoder.encode(newPassword));
        professional.setMustChangePassword(false);
        professionalRepository.save(professional);
    }

    /** Substitui o expediente. Agendamentos já marcados não são alterados. */
    @Transactional
    public void replaceSchedule(UUID professionalId, List<ScheduleSlot> slots) {
        Professional professional = findById(professionalId);
        validate(slots);

        scheduleRepository.deleteAll(scheduleRepository.findByProfessionalId(professionalId));
        for (ScheduleSlot slot : slots) {
            Schedule schedule = new Schedule();
            schedule.setProfessional(professional);
            schedule.setDayOfWeek(slot.dayOfWeek());
            schedule.setStartTime(slot.startTime());
            schedule.setEndTime(slot.endTime());
            schedule.setBlocked(slot.blocked());
            schedule.setActive(true);
            scheduleRepository.save(schedule);
        }
    }

    private void validate(List<ScheduleSlot> slots) {
        for (ScheduleSlot slot : slots) {
            String day = DAYS.get(slot.dayOfWeek());
            if (!slot.startTime().isBefore(slot.endTime())) {
                throw new IllegalArgumentException(day + ": o início deve ser antes do fim");
            }
            if (slot.blocked()) {
                continue;
            }
            businessHoursRepository.findById(slot.dayOfWeek()).ifPresent(hours -> {
                if (!hours.isOpen() || hours.getStartTime() == null || hours.getEndTime() == null) {
                    throw new IllegalArgumentException(day + ": o salão não funciona neste dia");
                }
                if (slot.startTime().isBefore(hours.getStartTime()) || slot.endTime().isAfter(hours.getEndTime())) {
                    throw new IllegalArgumentException(day + ": fora do horário de funcionamento ("
                            + hours.getStartTime() + " às " + hours.getEndTime() + ")");
                }
            });
            boolean overlaps = slots.stream().anyMatch(other -> other != slot && !other.blocked()
                    && other.dayOfWeek() == slot.dayOfWeek()
                    && other.startTime().isBefore(slot.endTime())
                    && other.endTime().isAfter(slot.startTime()));
            if (overlaps) {
                throw new IllegalArgumentException(day + ": há intervalos sobrepostos");
            }
        }
    }

    private void applyProfile(Professional professional, String name, String email, String cellphoneNumber) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String phone = cellphoneNumber.replaceAll("\\D", "");
        if (phone.length() < 10 || phone.length() > 11) {
            throw new IllegalArgumentException("Informe o telefone com DDD");
        }
        professionalRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(other -> !other.getId().equals(professional.getId()))
                .ifPresent(other -> {
                    throw new ConflictException("Já existe uma profissional com este e-mail");
                });
        professionalRepository.findByCellphoneNumber(phone)
                .filter(other -> !other.getId().equals(professional.getId()))
                .ifPresent(other -> {
                    throw new ConflictException("Já existe uma profissional com este telefone");
                });
        professional.setName(name.trim());
        professional.setEmail(normalizedEmail);
        professional.setCellphoneNumber(phone);
    }

    private String resolveDefaultPassword() {
        if (defaultPassword == null || defaultPassword.isBlank() || defaultPassword.length() < MIN_PASSWORD) {
            return FALLBACK_PASSWORD;
        }
        return defaultPassword;
    }

    private List<SalonService> servicesOf(List<UUID> ids) {
        return ids.stream().distinct()
                .map(id -> serviceRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Serviço não encontrado")))
                .toList();
    }

    private void replaceServices(Professional professional, List<SalonService> services) {
        Set<UUID> wanted = services.stream().map(SalonService::getId).collect(Collectors.toSet());
        Set<UUID> current = new HashSet<>();
        List<ProfessionalService> removed = new ArrayList<>();
        for (ProfessionalService link : linkRepository.findByProfessionalId(professional.getId())) {
            UUID serviceId = link.getService().getId();
            if (wanted.contains(serviceId)) {
                current.add(serviceId);
            } else {
                removed.add(link);
            }
        }
        linkRepository.deleteAll(removed);
        services.stream()
                .filter(service -> !current.contains(service.getId()))
                .forEach(service -> link(professional, service));
    }

    private void link(Professional professional, SalonService service) {
        ProfessionalService link = new ProfessionalService();
        link.setProfessional(professional);
        link.setService(service);
        linkRepository.save(link);
    }
}

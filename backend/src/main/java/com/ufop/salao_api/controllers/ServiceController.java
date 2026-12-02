package com.ufop.salao_api.controllers;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ufop.salao_api.controllers.payloads.service.ProfessionalSummary;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;
import com.ufop.salao_api.repositories.ProfessionalServiceRepository;
import com.ufop.salao_api.repositories.ServiceRepository;
import com.ufop.salao_api.controllers.payloads.service.ServiceRequest;
import com.ufop.salao_api.controllers.payloads.service.ServiceStatusRequest;
import com.ufop.salao_api.services.ServiceManagementService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
@RestController
@RequestMapping("/services")
public class ServiceController {
    private final ServiceRepository serviceRepository;
    private final ProfessionalServiceRepository professionalServiceRepository;
    private final ServiceManagementService serviceManagementService;

    public ServiceController(ServiceRepository serviceRepository, ProfessionalServiceRepository professionalServiceRepository,
        ServiceManagementService serviceManagementService) {
        this.serviceRepository = serviceRepository;
        this.professionalServiceRepository = professionalServiceRepository;
        this.serviceManagementService = serviceManagementService;
    }

    @PostMapping
    public ResponseEntity<SalonService> criar(@Valid @RequestBody ServiceRequest request) {
        SalonService service = serviceManagementService.criar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(service);
    }

    @GetMapping
    public ResponseEntity<List<SalonService>> listarServicosAtivos() {
        List<SalonService> services = serviceRepository.findByActiveTrue();
        return ResponseEntity.ok(services);
    }

    @GetMapping("/admin")
    public ResponseEntity<List<SalonService>> listarTodosServicos() {
        List<SalonService> services = serviceRepository.findAll();
        return ResponseEntity.ok(services);
    }

    @GetMapping("/{serviceId}")
    public ResponseEntity<SalonService> buscarPorId(@PathVariable UUID serviceId) {
        SalonService service = serviceManagementService.buscarPorId(serviceId);
        return ResponseEntity.ok(service);
    }

    @GetMapping("/{serviceId}/professionals")
    ResponseEntity<List<ProfessionalSummary>> findProfessionals(@PathVariable UUID serviceId) {
        if (!serviceRepository.existsById(serviceId)) {
            throw new RecursoNaoEncontradoException("Serviço não encontrado");
        }
        List<ProfessionalSummary> professionals = professionalServiceRepository.findByServiceId(serviceId).stream()
                .map(ps -> ps.getProfessional())
                .filter(p -> p != null && p.isActive())
                .sorted(Comparator.comparing(p -> p.getName(), String.CASE_INSENSITIVE_ORDER))
                .map(p -> new ProfessionalSummary(p.getId(), p.getName()))
                .toList();
        return ResponseEntity.ok(professionals);
    }

    @PutMapping("/{serviceId}")
    public ResponseEntity<SalonService> atualizar(@PathVariable UUID serviceId, @Valid @RequestBody ServiceRequest request) {
        SalonService service = serviceManagementService.atualizar(serviceId, request);
        return ResponseEntity.ok(service);
    }

    @PatchMapping("/{serviceId}/status")
    public ResponseEntity<SalonService> alterarStatus(@PathVariable UUID serviceId, @Valid @RequestBody ServiceStatusRequest request) {
        SalonService service = serviceManagementService.alterarStatus(serviceId, request.active());
        return ResponseEntity.ok(service);
    }
}

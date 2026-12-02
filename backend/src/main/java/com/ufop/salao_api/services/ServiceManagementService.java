package com.ufop.salao_api.services;

import com.ufop.salao_api.controllers.payloads.service.ServiceRequest;
import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.repositories.ServiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import com.ufop.salao_api.exception.RecursoNaoEncontradoException;

@Service
public class ServiceManagementService {

    private final ServiceRepository serviceRepository;

    public ServiceManagementService(ServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    @Transactional
    public SalonService criar(ServiceRequest request) {
        SalonService service = new SalonService();

        service.setName(request.name().trim());
        service.setDescription(request.description());
        service.setObservations(request.observations());
        service.setPrice(request.price());
        service.setDuration(request.duration());
        service.setCategory(request.category());
        service.setPopular(Boolean.TRUE.equals(request.popular()));
        service.setActive(true);

        return serviceRepository.save(service);
    }

    @Transactional(readOnly = true)
    public SalonService buscarPorId(UUID id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));
    }

    @Transactional
    public SalonService atualizar(UUID id, ServiceRequest request) {
        SalonService service = buscarPorId(id);

        service.setName(request.name().trim());
        service.setDescription(request.description());
        service.setObservations(request.observations());
        service.setPrice(request.price());
        service.setDuration(request.duration());
        service.setCategory(request.category());
        service.setPopular(Boolean.TRUE.equals(request.popular()));

        return serviceRepository.save(service);
    }

    @Transactional
    public SalonService alterarStatus(UUID id, boolean ativo) {
        SalonService service = buscarPorId(id);
        service.setActive(ativo);
        return serviceRepository.save(service);
    }
}

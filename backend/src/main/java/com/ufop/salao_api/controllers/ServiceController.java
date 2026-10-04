package com.ufop.salao_api.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ufop.salao_api.entities.SalonService;
import com.ufop.salao_api.repositories.ServiceRepository;

@RestController
@RequestMapping("/services")
public class ServiceController {

    @Autowired
    ServiceRepository serviceRepository;

    @GetMapping
    ResponseEntity<List<SalonService>> findAllService() {
        List<SalonService> services = serviceRepository.findAll();
        return ResponseEntity.ok(services);
    }
}

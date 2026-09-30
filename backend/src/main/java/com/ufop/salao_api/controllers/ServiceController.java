package com.ufop.salao_api.controllers;

import com.ufop.salao_api.entities.Service;
import com.ufop.salao_api.repositories.ServiceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/services")
public class ServiceController {

    @Autowired
    ServiceRepository serviceRepository;

    @GetMapping
    ResponseEntity<List<Service>> findAllService() {
        List<Service> services = serviceRepository.findAll();
        return ResponseEntity.ok(services);
    }
}

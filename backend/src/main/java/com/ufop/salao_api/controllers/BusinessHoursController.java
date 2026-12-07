package com.ufop.salao_api.controllers;

import com.ufop.salao_api.controllers.payloads.businesshours.BusinessHoursResponse;
import com.ufop.salao_api.controllers.payloads.businesshours.BusinessHoursUpdateRequest;
import com.ufop.salao_api.services.BusinessHoursService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/business-hours")
public class BusinessHoursController {

    private final BusinessHoursService businessHoursService;

    public BusinessHoursController(BusinessHoursService businessHoursService) {
        this.businessHoursService = businessHoursService;
    }

    @GetMapping
    public ResponseEntity<List<BusinessHoursResponse>> listar() {
        return ResponseEntity.ok(businessHoursService.listar());
    }

    @PutMapping
    public ResponseEntity<List<BusinessHoursResponse>> atualizar(@Valid @RequestBody BusinessHoursUpdateRequest request) {
        return ResponseEntity.ok(businessHoursService.atualizar(request));
    }
}
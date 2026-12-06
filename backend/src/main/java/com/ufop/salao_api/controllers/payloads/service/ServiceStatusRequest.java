package com.ufop.salao_api.controllers.payloads.service;

import jakarta.validation.constraints.NotNull;

public record ServiceStatusRequest(@NotNull Boolean active) {
    
}
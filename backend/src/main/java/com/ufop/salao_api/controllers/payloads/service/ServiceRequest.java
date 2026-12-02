package com.ufop.salao_api.controllers.payloads.service;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.ufop.salao_api.entities.enums.Category;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceRequest(
        @NotBlank
        @Size(max = 120)
        String name,

        @Size(max = 500)
        String description,

        @Size(max = 1000)
        String observations,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @NotNull
        @Positive
        Integer duration,

        @NotNull
        Category category,

        @JsonAlias("isPopular")
        Boolean popular
) {}

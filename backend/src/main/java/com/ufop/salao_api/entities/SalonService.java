package com.ufop.salao_api.entities;

import java.util.UUID;

import com.ufop.salao_api.entities.enums.Category;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "services")
@Data
@NoArgsConstructor
public class SalonService {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String name;
    private String description;
    private String observations;
    private Double price;
    private Integer duration;

    @Enumerated(EnumType.STRING)
    private Category category;
    private boolean isPopular = false;
    private boolean active = true;
}

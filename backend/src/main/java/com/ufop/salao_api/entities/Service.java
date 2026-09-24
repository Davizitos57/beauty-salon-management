package com.ufop.salao_api.entities;

import com.ufop.salao_api.entities.enums.Category;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "services")
@Data
@NoArgsConstructor
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String name;
    private String description;
    private String observations;
    private Double price;
    private Duration duration;
    private Category category;
    private boolean isPopular = false;
    private boolean active = true;
}

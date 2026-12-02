package com.ufop.salao_api.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.ufop.salao_api.entities.enums.AppointmentItemStatus;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "appointment_items")
@Getter
@Setter
@NoArgsConstructor
public class AppointmentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @ManyToOne(optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private SalonService service;

    @ManyToOne(optional = false)
    @JoinColumn(name = "professional_id", nullable = false)
    private Professional professional;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime startDateTime;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime endDateTime;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Integer plannedDuration;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal appliedPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AppointmentItemStatus status = AppointmentItemStatus.SCHEDULED;

    @Size(max = 1000)
    @Column(length = 1000)
    private String observation;
}

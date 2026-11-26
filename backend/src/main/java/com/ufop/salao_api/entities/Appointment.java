package com.ufop.salao_api.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.ufop.salao_api.entities.enums.AppointmentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "appointments")
@Data
@NoArgsConstructor
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String reservationCode;

    @ManyToOne
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne
    @JoinColumn(name = "service_id")
    private SalonService service;

    @ManyToOne
    @JoinColumn(name = "professional_id")
    private Professional professional;

    private LocalDate date;
    private LocalTime startDateTime;
    private LocalTime endDateTime;
    private String generalObservation;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime lastUpdateAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    /** Momento em que o e-mail de lembrete (24h antes) foi enviado; nulo se ainda não foi. */
    private LocalDateTime reminderSentAt;

    public Appointment(String reservationCode, Client client, SalonService service, Professional professional, LocalDate date, LocalTime startDateTime, LocalTime endDateTime, String generalObservation) {
        this.reservationCode = reservationCode;
        this.client = client;
        this.service = service;
        this.professional = professional;
        this.date = date;
        this.startDateTime = startDateTime;
        this.endDateTime = endDateTime;
        this.generalObservation = generalObservation;
    }
}

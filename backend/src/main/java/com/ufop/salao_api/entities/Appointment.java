package com.ufop.salao_api.entities;

import com.ufop.salao_api.entities.enums.AppointmentStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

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
    private Service service;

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
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    public Appointment(String reservationCode, Client client, Service service, Professional professional, LocalDate date, LocalTime startDateTime, LocalTime endDateTime, String generalObservation) {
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

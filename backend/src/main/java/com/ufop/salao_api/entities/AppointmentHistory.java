package com.ufop.salao_api.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import com.ufop.salao_api.entities.enums.AppointmentHistoryType;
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
@Table(name = "appointment_history")
@Data
@NoArgsConstructor
public class AppointmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentHistoryType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status")
    private AppointmentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status")
    private AppointmentStatus newStatus;

    @Column(name = "previous_date")
    private LocalDate previousDate;

    @Column(name = "previous_time")
    private LocalTime previousTime;

    @Column(name = "new_date")
    private LocalDate newDate;

    @Column(name = "new_time")
    private LocalTime newTime;

    private String descricao;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    public AppointmentHistory(Appointment appointment, AppointmentHistoryType type, AppointmentStatus previousStatus, AppointmentStatus newStatus, 
        LocalDate previousDate, LocalTime previousTime, LocalDate newDate, LocalTime newTime, String descricao) {
        this.appointment = appointment;
        this.type = type;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.previousDate = previousDate;
        this.previousTime = previousTime;
        this.newDate = newDate;
        this.newTime = newTime;
        this.descricao = descricao;
        this.changedAt = LocalDateTime.now();
    }
}
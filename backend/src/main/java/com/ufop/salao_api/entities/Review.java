package com.ufop.salao_api.entities;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity 
@Table (name = "reviews")
@Data 
@NoArgsConstructor 
public class Review {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne 
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment; 

    @Min(1)
    @Max(5)
    @Column (nullable = false)
    private Integer nota;
    
    @Column (nullable = false)
    private String comentario; 
    
    @Column(name = "data_postagem", nullable = false)
    private LocalDate dataPostagem; 

    public Review(Appointment appointment, Integer nota, String comentario){
        this.appointment = appointment;
        this.nota = nota; 
        this.comentario = comentario;
        this.dataPostagem = LocalDate.now();
    }

}

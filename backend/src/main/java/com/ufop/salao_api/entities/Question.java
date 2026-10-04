package com.ufop.salao_api.entities;

import java.time.LocalDate;
import java.util.UUID;

import com.ufop.salao_api.entities.enums.QuestionStatus;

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
@Table (name = "questions")
@Data 
@NoArgsConstructor 
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne 
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Column(nullable = false)
    private String pergunta; 
    private String resposta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionStatus status;

    @Column(name = "data_envio", nullable = false)
    private LocalDate dataEnvio;

    @Column(name = "data_resposta")
    private LocalDate dataResposta;

    public Question(Client client, String pergunta) {
        this.client = client;
        this.pergunta = pergunta;
        this.status = QuestionStatus.PENDING;
        this.dataEnvio = LocalDate.now();
    }
}

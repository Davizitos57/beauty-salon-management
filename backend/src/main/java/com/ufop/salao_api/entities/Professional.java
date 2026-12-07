package com.ufop.salao_api.entities;

import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;


@Entity
@Table(name = "professionales")
@Data
@NoArgsConstructor
public class Professional {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank 
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String name;

    @Email
    @Size(max = 150)
    @Column(length = 150)
    private String email;

    @NotBlank
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    @Column(nullable = false)
    private String password;

    @NotBlank 
    @Size(max = 20)
    @Column(nullable = false, unique = true, length = 20)
    private String cellphoneNumber;
    
    @Column(nullable = false)
    private boolean active = true;

    /** Acesso total ao painel; a profissional continua atendendo normalmente. */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean admin;

    /** Verdadeiro enquanto a conta usa a senha padrão. */
    @Column(name = "must_change_password", nullable = false, columnDefinition = "boolean default false")
    private boolean mustChangePassword;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}

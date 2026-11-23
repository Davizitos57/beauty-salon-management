package com.ufop.salao_api.entities;

import java.util.UUID;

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

@Table(name = "clients")
@Entity
@Data
@NoArgsConstructor
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @NotBlank 
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String name;

    @NotBlank 
    @Size(max = 20)
    @Column(nullable = false, unique = true, length = 20)
    private String cellphoneNumber;

    @Email
    @Size(max = 150)
    @Column(length = 150)
    private String email;
}

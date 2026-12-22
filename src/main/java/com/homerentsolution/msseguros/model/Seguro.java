package com.homerentsolution.msseguros.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "seguros")
@Getter
@Setter
public class Seguro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idSeguro;

    // Plan contratado: "basico" o "premium" (ver PlanSeguro)
    @NotBlank(message = "El tipo de seguro es obligatorio")
    @Column(nullable = false)
    private String tipo;

    // Monto máximo que cubre el seguro; lo fija el plan
    @NotNull(message = "La cobertura es obligatoria")
    @Positive(message = "La cobertura debe ser positiva")
    @Column(nullable = false)
    private Double cobertura;

    // Noches de la reserva al momento de contratar
    private Integer noches;

    // Lo que paga el inquilino: noches × precio por noche del plan
    private Double precio;

    // Una reserva tiene como máximo un seguro
    @NotNull(message = "El id de reserva es obligatorio")
    @Positive(message = "El id de reserva debe ser positivo")
    @Column(nullable = false, unique = true)
    private Long idReserva;
}
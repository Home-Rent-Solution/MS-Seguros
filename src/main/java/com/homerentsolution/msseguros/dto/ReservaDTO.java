package com.homerentsolution.msseguros.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Los datos de una reserva de MS-Reservas que necesita MS-Seguros
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReservaDTO {
    private Long idReserva;
    private Long idInquilino;
    private String estadoReserva;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
}

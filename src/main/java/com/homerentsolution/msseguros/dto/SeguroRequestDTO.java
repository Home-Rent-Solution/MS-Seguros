package com.homerentsolution.msseguros.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

// El cliente solo elige el plan y la reserva: la cobertura y el precio los calcula MS-Seguros
@Getter
@Setter
@Schema(
        name = "SeguroRequestDTO",
        description = "Datos necesarios para contratar un seguro"
)
public class SeguroRequestDTO {

    @Schema(
            description = "Plan de seguro: basico o premium",
            example = "premium"
    )
    @NotBlank(message = "El tipo de seguro es obligatorio")
    private String tipo;

    @Schema(
            description = "ID de la reserva asociada",
            example = "1"
    )
    @NotNull(message = "El id de reserva es obligatorio")
    @Positive(message = "El id de reserva debe ser positivo")
    private Long idReserva;
}
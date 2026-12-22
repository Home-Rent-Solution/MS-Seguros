package com.homerentsolution.msseguros.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(
        name = "SeguroResponseDTO",
        description = "Respuesta con información del seguro"
)
public class SeguroResponseDTO {

    @Schema(description = "Identificador único del seguro", example = "1")
    private Long idSeguro;

    @Schema(description = "Plan contratado", example = "premium")
    private String tipo;

    @Schema(description = "Monto máximo que cubre el seguro", example = "1500000")
    private Double cobertura;

    @Schema(description = "Noches de la reserva al contratar", example = "5")
    private Integer noches;

    @Schema(description = "Precio total del seguro (noches × precio por noche)", example = "35000")
    private Double precio;

    @Schema(description = "Identificador de la reserva asociada", example = "1")
    private Long idReserva;
}
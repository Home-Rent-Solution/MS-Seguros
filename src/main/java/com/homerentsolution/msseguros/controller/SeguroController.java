package com.homerentsolution.msseguros.controller;

import com.homerentsolution.msseguros.dto.PlanSeguroDTO;
import com.homerentsolution.msseguros.dto.SeguroRequestDTO;
import com.homerentsolution.msseguros.dto.SeguroResponseDTO;
import com.homerentsolution.msseguros.service.SeguroService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

// Agrupa todos los endpoints de seguros en una seccion de Swagger.
// Permisos (los aplica el API Gateway): ver los planes es público; contratar y ver los
// propios es para inquilinos; el resto es solo para el administrador.
@Tag(
        name = "Seguros",
        description = "Operaciones relacionadas con seguros"
)
@RestController
@RequestMapping("/api/v1/seguros")
public class SeguroController {

    // Cabeceras con los datos del token que agrega el API Gateway
    private static final String CABECERA_ROL = "X-Usuario-Rol";
    private static final String CABECERA_CORREO = "X-Usuario-Correo";

    @Autowired
    private SeguroService service;

    private static final Logger log =
            LoggerFactory.getLogger(SeguroController.class);

    @Operation(
            summary = "Planes de seguro",
            description = "Planes que se pueden contratar, con su cobertura y precio por noche"
    )
    @ApiResponse(responseCode = "200", description = "Planes obtenidos correctamente")
    @GetMapping("/planes")
    public ResponseEntity<List<PlanSeguroDTO>> planes() {
        return ResponseEntity.ok(service.planes());
    }

    @Operation(
            summary = "Mis seguros",
            description = "Seguros de las reservas del inquilino que inició sesión"
    )
    @ApiResponse(responseCode = "200", description = "Seguros obtenidos correctamente")
    @GetMapping("/mis-seguros")
    public ResponseEntity<List<SeguroResponseDTO>> misSeguros(
            @RequestHeader(value = CABECERA_ROL, required = false) String rol,
            @RequestHeader(value = CABECERA_CORREO, required = false) String correo) {
        log.info("Listando los seguros de {}", correo);
        return ResponseEntity.ok(service.misSeguros(rol, correo));
    }

    @Operation(
            summary = "Listar seguros",
            description = "Obtiene todos los seguros registrados"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Seguros obtenidos correctamente"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    @GetMapping
    public ResponseEntity<List<SeguroResponseDTO>> listar() {
        log.info("Listando todos los seguros");
        return ResponseEntity.ok(service.listar());
    }

    @Operation(
            summary = "Contratar seguro",
            description = "Contrata un plan para una reserva pendiente o confirmada. Un inquilino solo puede "
                    + "asegurar sus propias reservas. La cobertura y el precio los calcula el servicio."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Seguro contratado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o la reserva no se puede asegurar")
    })
    @PostMapping
    public ResponseEntity<SeguroResponseDTO> guardar(
            @Valid @RequestBody SeguroRequestDTO dto,
            @RequestHeader(value = CABECERA_ROL, required = false) String rol,
            @RequestHeader(value = CABECERA_CORREO, required = false) String correo) {
        log.info("Contratando seguro {} para la reserva {}", dto.getTipo(), dto.getIdReserva());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.guardar(dto, rol, correo));
    }

    @Operation(
            summary = "Buscar seguro",
            description = "Obtiene un seguro por su identificador"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Seguro encontrado"),
            @ApiResponse(responseCode = "400", description = "Seguro no encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<SeguroResponseDTO> buscar(
            @PathVariable Long id) {
        log.info("Buscando seguro con ID: {}", id);
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @Operation(
            summary = "Cambiar el plan de un seguro",
            description = "Cambia el plan y recalcula la cobertura y el precio"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Seguro actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o seguro no encontrado")
    })
    @PutMapping("/{id}")
    public ResponseEntity<SeguroResponseDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody SeguroRequestDTO dto) {
        log.info("Actualizando seguro con ID: {}", id);
        return ResponseEntity.ok(service.actualizar(id, dto));
    }

    @Operation(
            summary = "Eliminar seguro",
            description = "Elimina un seguro existente"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Seguro eliminado correctamente"),
            @ApiResponse(responseCode = "400", description = "Seguro no encontrado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id) {
        log.warn("Eliminando seguro con ID: {}", id);
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Buscar por tipo",
            description = "Obtiene los seguros de un plan"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Seguros encontrados"),
            @ApiResponse(responseCode = "400", description = "No existen seguros para el tipo indicado")
    })
    @GetMapping("/tipo/{tipo}")
    public ResponseEntity<List<SeguroResponseDTO>> buscarPorTipo(
            @PathVariable String tipo) {
        log.info("Buscando seguros del tipo: {}", tipo);
        return ResponseEntity.ok(service.buscarPorTipo(tipo));
    }

    @Operation(
            summary = "Buscar por reserva",
            description = "Obtiene el seguro de una reserva (lista vacía si no tiene)"
    )
    @ApiResponse(responseCode = "200", description = "Seguros de la reserva")
    @GetMapping("/reserva/{id}")
    public ResponseEntity<List<SeguroResponseDTO>> buscarPorReserva(
            @PathVariable Long id) {
        log.info("Buscando seguros para reserva con ID: {}", id);
        return ResponseEntity.ok(service.buscarPorReserva(id));
    }

    @Operation(
            summary = "Buscar seguros ordenados",
            description = "Obtiene los seguros de un plan ordenados por cobertura descendente"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Seguros encontrados"),
            @ApiResponse(responseCode = "400", description = "No existen seguros para el tipo indicado")
    })
    @GetMapping("/tipo/ordenado/{tipo}")
    public ResponseEntity<List<SeguroResponseDTO>> buscarPorTipoOrdenado(
            @PathVariable String tipo) {
        log.info("Buscando seguros ordenados por cobertura del tipo: {}", tipo);
        return ResponseEntity.ok(service.buscarPorTipoOrdenado(tipo));
    }
}
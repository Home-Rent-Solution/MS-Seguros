package com.homerentsolution.msseguros.client;

import com.homerentsolution.msseguros.dto.ReservaDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;

// Se reenvían las cabeceras de la sesión que pone el API Gateway: así MS-Reservas aplica
// sus propias reglas (un inquilino solo ve sus reservas y recibe 403 si pide una ajena).
@FeignClient(
        name = "ms-reservas",
        url = "${ms.reservas.url}"
)
public interface ReservaClient {

    @GetMapping("/api/v1/reservas/{id}")
    ReservaDTO buscarReserva(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Usuario-Rol", required = false) String rol,
            @RequestHeader(value = "X-Usuario-Correo", required = false) String correo
    );

    @GetMapping("/api/v1/reservas")
    List<ReservaDTO> listarReservas(
            @RequestHeader(value = "X-Usuario-Rol", required = false) String rol,
            @RequestHeader(value = "X-Usuario-Correo", required = false) String correo
    );
}
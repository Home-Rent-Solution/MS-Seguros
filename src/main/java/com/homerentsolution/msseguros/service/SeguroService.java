package com.homerentsolution.msseguros.service;

import com.homerentsolution.msseguros.client.ReservaClient;
import com.homerentsolution.msseguros.dto.PlanSeguroDTO;
import com.homerentsolution.msseguros.dto.ReservaDTO;
import com.homerentsolution.msseguros.dto.SeguroRequestDTO;
import com.homerentsolution.msseguros.dto.SeguroResponseDTO;
import com.homerentsolution.msseguros.model.PlanSeguro;
import com.homerentsolution.msseguros.model.Seguro;
import com.homerentsolution.msseguros.repository.SeguroRepository;

import feign.FeignException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SeguroService {

    private static final Logger log =
            LoggerFactory.getLogger(SeguroService.class);

    // Solo se aseguran reservas pendientes: el seguro se paga con Webpay junto con la reserva
    // (MS-Pagos suma su precio al monto), así que una reserva ya pagada no puede agregarlo.
    private static final Set<String> ESTADOS_ASEGURABLES = Set.of("PENDIENTE");

    @Autowired
    private SeguroRepository repository;

    @Autowired
    private ReservaClient reservaClient;

    // GET /seguros/planes
    public List<PlanSeguroDTO> planes() {
        return Arrays.stream(PlanSeguro.values())
                .map(PlanSeguroDTO::desde)
                .collect(Collectors.toList());
    }

    public List<SeguroResponseDTO> listar() {
        log.info("Consultando todos los seguros");
        return repository.findAll()
                .stream()
                .map(this::convertirDTO)
                .collect(Collectors.toList());
    }

    // POST /seguros. rol y correo son los de la sesión (cabeceras que pone el API Gateway).
    public SeguroResponseDTO guardar(SeguroRequestDTO dto, String rol, String correo) {
        log.info("Contratando seguro {} para la reserva {}", dto.getTipo(), dto.getIdReserva());

        PlanSeguro plan = PlanSeguro.desde(dto.getTipo());
        ReservaDTO reserva = buscarReserva(dto.getIdReserva(), rol, correo);

        if (!ESTADOS_ASEGURABLES.contains(reserva.getEstadoReserva())) {
            throw new RuntimeException("Solo se pueden asegurar reservas pendientes de pago");
        }
        if (repository.existsByIdReserva(dto.getIdReserva())) {
            throw new RuntimeException("Esta reserva ya tiene un seguro");
        }

        int noches = calcularNoches(reserva);
        Seguro seguro = new Seguro();
        seguro.setIdReserva(dto.getIdReserva());
        aplicarPlan(seguro, plan, noches);

        Seguro guardado = repository.save(seguro);
        log.info("Seguro {} guardado: {} noches, precio {}", guardado.getIdSeguro(), noches, guardado.getPrecio());
        return convertirDTO(guardado);
    }

    // GET /seguros/mis-seguros: MS-Reservas devuelve solo las reservas del inquilino de la sesión
    public List<SeguroResponseDTO> misSeguros(String rol, String correo) {
        List<Long> idsReserva;
        try {
            idsReserva = reservaClient.listarReservas(rol, correo)
                    .stream()
                    .map(ReservaDTO::getIdReserva)
                    .collect(Collectors.toList());
        } catch (FeignException e) {
            throw new RuntimeException("No se puede conectar con ms-reservas");
        }
        if (idsReserva.isEmpty()) {
            return List.of();
        }
        return repository.findByIdReservaIn(idsReserva)
                .stream()
                .map(this::convertirDTO)
                .collect(Collectors.toList());
    }

    public SeguroResponseDTO buscarPorId(Long id) {
        log.info("Buscando seguro con ID {}", id);
        return convertirDTO(buscarSeguro(id));
    }

    // PUT /seguros/{id} (administrador): cambia el plan y recalcula cobertura y precio
    public SeguroResponseDTO actualizar(Long id, SeguroRequestDTO dto) {
        log.info("Actualizando seguro con ID {}", id);
        Seguro seguro = buscarSeguro(id);
        PlanSeguro plan = PlanSeguro.desde(dto.getTipo());
        int noches = seguro.getNoches() != null ? seguro.getNoches() : 1;
        aplicarPlan(seguro, plan, noches);
        return convertirDTO(repository.save(seguro));
    }

    public void eliminar(Long id) {
        log.warn("Eliminando seguro con ID {}", id);
        repository.delete(buscarSeguro(id));
    }

    public List<SeguroResponseDTO> buscarPorTipo(String tipo) {
        log.info("Buscando seguros tipo {}", tipo);
        List<Seguro> seguros = repository.findByTipo(tipo);
        if (seguros.isEmpty()) {
            throw new RuntimeException("No existen seguros para este tipo");
        }
        return seguros.stream()
                .map(this::convertirDTO)
                .collect(Collectors.toList());
    }

    // Lista vacía si la reserva no tiene seguro
    public List<SeguroResponseDTO> buscarPorReserva(Long idReserva) {
        log.info("Buscando seguros para reserva {}", idReserva);
        return repository.findByIdReserva(idReserva)
                .stream()
                .map(this::convertirDTO)
                .collect(Collectors.toList());
    }

    public List<SeguroResponseDTO> buscarPorTipoOrdenado(String tipo) {
        log.info("Buscando seguros ordenados para tipo {}", tipo);
        List<Seguro> seguros = repository.findByTipoOrderByCoberturaDesc(tipo);
        if (seguros.isEmpty()) {
            throw new RuntimeException("No existen seguros ordenados para este tipo");
        }
        return seguros.stream()
                .map(this::convertirDTO)
                .collect(Collectors.toList());
    }

    // MS-Reservas responde 403 si un inquilino pide una reserva que no es suya
    private ReservaDTO buscarReserva(Long idReserva, String rol, String correo) {
        try {
            return reservaClient.buscarReserva(idReserva, rol, correo);
        } catch (FeignException.Forbidden e) {
            throw new RuntimeException("Solo puedes asegurar tus propias reservas");
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("La reserva no existe");
        } catch (FeignException e) {
            throw new RuntimeException("No se puede conectar con ms-reservas");
        }
    }

    // Noches entre la fecha de llegada y la de salida (mínimo 1)
    private int calcularNoches(ReservaDTO reserva) {
        if (reserva.getFechaInicio() == null || reserva.getFechaFin() == null) {
            throw new RuntimeException("La reserva no tiene fechas");
        }
        long noches = ChronoUnit.DAYS.between(
                reserva.getFechaInicio().toLocalDate(),
                reserva.getFechaFin().toLocalDate());
        return (int) Math.max(1, noches);
    }

    private void aplicarPlan(Seguro seguro, PlanSeguro plan, int noches) {
        seguro.setTipo(plan.getTipo());
        seguro.setCobertura(plan.getCobertura());
        seguro.setNoches(noches);
        seguro.setPrecio(noches * plan.getPrecioNoche());
    }

    private Seguro buscarSeguro(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Seguro no encontrado"));
    }

    private SeguroResponseDTO convertirDTO(Seguro seguro) {
        SeguroResponseDTO response = new SeguroResponseDTO();
        response.setIdSeguro(seguro.getIdSeguro());
        response.setTipo(seguro.getTipo());
        response.setCobertura(seguro.getCobertura());
        response.setNoches(seguro.getNoches());
        response.setPrecio(seguro.getPrecio());
        response.setIdReserva(seguro.getIdReserva());
        return response;
    }
}
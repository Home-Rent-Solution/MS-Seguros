package com.homerentsolution.msseguros.service;

import com.homerentsolution.msseguros.client.ReservaClient;
import com.homerentsolution.msseguros.dto.PlanSeguroDTO;
import com.homerentsolution.msseguros.dto.ReservaDTO;
import com.homerentsolution.msseguros.dto.SeguroRequestDTO;
import com.homerentsolution.msseguros.dto.SeguroResponseDTO;
import com.homerentsolution.msseguros.model.Seguro;
import com.homerentsolution.msseguros.repository.SeguroRepository;

import feign.FeignException;
import feign.Request;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeguroServiceTest {

    private static final String ROL = "INQUILINO";
    private static final String CORREO = "inquilino@duoc.cl";

    @Mock
    private SeguroRepository repository;

    @Mock
    private ReservaClient reservaClient;

    @InjectMocks
    private SeguroService service;

    // Reserva de 5 noches (del 10 al 15) en el estado indicado
    private ReservaDTO reserva(Long id, String estado) {
        return new ReservaDTO(id, 1L, estado,
                LocalDateTime.of(2027, 1, 10, 14, 0),
                LocalDateTime.of(2027, 1, 15, 11, 0));
    }

    private SeguroRequestDTO solicitud(String tipo, Long idReserva) {
        SeguroRequestDTO dto = new SeguroRequestDTO();
        dto.setTipo(tipo);
        dto.setIdReserva(idReserva);
        return dto;
    }

    private Seguro seguro(Long id, String tipo, Long idReserva) {
        Seguro seguro = new Seguro();
        seguro.setIdSeguro(id);
        seguro.setTipo(tipo);
        seguro.setCobertura(500000.0);
        seguro.setNoches(5);
        seguro.setPrecio(15000.0);
        seguro.setIdReserva(idReserva);
        return seguro;
    }

    // Error HTTP que lanzaría Feign si MS-Reservas respondiera con ese código
    private FeignException errorDeReservas(int status) {
        Request peticion = Request.create(Request.HttpMethod.GET, "/api/v1/reservas/1",
                new HashMap<>(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("buscarReserva",
                feign.Response.builder().status(status).reason("error").request(peticion)
                        .headers(new HashMap<>()).build());
    }

    @Test
    void planes_devuelveBasicoYPremiumConSusPrecios() {
        List<PlanSeguroDTO> planes = service.planes();

        assertEquals(2, planes.size());
        assertEquals("basico", planes.get(0).tipo());
        assertEquals(500000.0, planes.get(0).cobertura());
        assertEquals(3000.0, planes.get(0).precioNoche());
        assertEquals("premium", planes.get(1).tipo());
        assertEquals(1500000.0, planes.get(1).cobertura());
        assertEquals(7000.0, planes.get(1).precioNoche());
    }

    @Test
    void listar_debeRetornarListaSeguros() {
        when(repository.findAll()).thenReturn(List.of(seguro(1L, "premium", 1L)));

        List<SeguroResponseDTO> resultado = service.listar();

        assertEquals(1, resultado.size());
        assertEquals("premium", resultado.get(0).getTipo());
    }

    @Test
    void guardar_calculaCoberturaYPrecioSegunElPlanYLasNoches() {
        when(reservaClient.buscarReserva(1L, ROL, CORREO)).thenReturn(reserva(1L, "PENDIENTE"));
        when(repository.existsByIdReserva(1L)).thenReturn(false);
        when(repository.save(any(Seguro.class))).thenAnswer(invocacion -> {
            Seguro guardado = invocacion.getArgument(0);
            guardado.setIdSeguro(10L);
            return guardado;
        });

        SeguroResponseDTO resultado = service.guardar(solicitud("Premium", 1L), ROL, CORREO);

        assertEquals(10L, resultado.getIdSeguro());
        assertEquals("premium", resultado.getTipo());
        assertEquals(1500000.0, resultado.getCobertura());
        assertEquals(5, resultado.getNoches());
        assertEquals(35000.0, resultado.getPrecio()); // 5 noches × $7.000
        assertEquals(1L, resultado.getIdReserva());
    }

    @Test
    void guardar_rechazaReservasYaPagadas() {
        // El seguro se paga junto con la reserva: una reserva confirmada ya está pagada
        when(reservaClient.buscarReserva(2L, ROL, CORREO)).thenReturn(reserva(2L, "CONFIRMADA"));

        assertEquals("Solo se pueden asegurar reservas pendientes de pago",
                assertThrows(RuntimeException.class,
                        () -> service.guardar(solicitud("basico", 2L), ROL, CORREO)).getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void guardar_rechazaTipoInvalido() {
        assertEquals("Tipo de seguro inválido",
                assertThrows(RuntimeException.class,
                        () -> service.guardar(solicitud("otro", 1L), ROL, CORREO)).getMessage());
        verifyNoInteractions(reservaClient);
    }

    @Test
    void guardar_rechazaReservasCanceladasOFinalizadas() {
        when(reservaClient.buscarReserva(3L, ROL, CORREO)).thenReturn(reserva(3L, "CANCELADA"));

        assertEquals("Solo se pueden asegurar reservas pendientes de pago",
                assertThrows(RuntimeException.class,
                        () -> service.guardar(solicitud("basico", 3L), ROL, CORREO)).getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void guardar_rechazaUnSegundoSeguroParaLaMismaReserva() {
        when(reservaClient.buscarReserva(1L, ROL, CORREO)).thenReturn(reserva(1L, "PENDIENTE"));
        when(repository.existsByIdReserva(1L)).thenReturn(true);

        assertEquals("Esta reserva ya tiene un seguro",
                assertThrows(RuntimeException.class,
                        () -> service.guardar(solicitud("basico", 1L), ROL, CORREO)).getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void guardar_rechazaReservasDeOtroInquilino() {
        when(reservaClient.buscarReserva(1L, ROL, CORREO)).thenThrow(errorDeReservas(403));

        assertEquals("Solo puedes asegurar tus propias reservas",
                assertThrows(RuntimeException.class,
                        () -> service.guardar(solicitud("basico", 1L), ROL, CORREO)).getMessage());
    }

    @Test
    void guardar_rechazaReservaInexistente() {
        when(reservaClient.buscarReserva(99L, ROL, CORREO)).thenThrow(errorDeReservas(404));

        assertEquals("La reserva no existe",
                assertThrows(RuntimeException.class,
                        () -> service.guardar(solicitud("basico", 99L), ROL, CORREO)).getMessage());
    }

    @Test
    void misSeguros_devuelveLosSegurosDeLasReservasDelInquilino() {
        when(reservaClient.listarReservas(ROL, CORREO))
                .thenReturn(List.of(reserva(1L, "PENDIENTE"), reserva(2L, "CONFIRMADA")));
        when(repository.findByIdReservaIn(List.of(1L, 2L))).thenReturn(List.of(seguro(5L, "premium", 2L)));

        List<SeguroResponseDTO> resultado = service.misSeguros(ROL, CORREO);

        assertEquals(1, resultado.size());
        assertEquals(2L, resultado.get(0).getIdReserva());
    }

    @Test
    void misSeguros_sinReservasDevuelveListaVacia() {
        when(reservaClient.listarReservas(ROL, CORREO)).thenReturn(List.of());

        assertTrue(service.misSeguros(ROL, CORREO).isEmpty());
        verify(repository, never()).findByIdReservaIn(anyList());
    }

    @Test
    void buscarPorId_cuandoExiste_debeRetornarSeguro() {
        when(repository.findById(1L)).thenReturn(Optional.of(seguro(1L, "premium", 1L)));

        assertEquals("premium", service.buscarPorId(1L).getTipo());
    }

    @Test
    void buscarPorId_cuandoNoExiste_debeLanzarExcepcion() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertEquals("Seguro no encontrado",
                assertThrows(RuntimeException.class, () -> service.buscarPorId(1L)).getMessage());
    }

    @Test
    void actualizar_cambiaElPlanYRecalculaElPrecio() {
        Seguro existente = seguro(1L, "basico", 1L); // 5 noches
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Seguro.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        SeguroResponseDTO resultado = service.actualizar(1L, solicitud("premium", 1L));

        assertEquals("premium", resultado.getTipo());
        assertEquals(1500000.0, resultado.getCobertura());
        assertEquals(35000.0, resultado.getPrecio());
    }

    @Test
    void actualizar_rechazaSeguroInexistente() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> service.actualizar(1L, solicitud("premium", 1L)));
    }

    @Test
    void actualizar_rechazaTipoInvalido() {
        when(repository.findById(1L)).thenReturn(Optional.of(seguro(1L, "basico", 1L)));

        assertEquals("Tipo de seguro inválido",
                assertThrows(RuntimeException.class,
                        () -> service.actualizar(1L, solicitud("otro", 1L))).getMessage());
    }

    @Test
    void eliminar_cuandoExiste_debeEliminarSeguro() {
        Seguro seguro = seguro(1L, "premium", 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(seguro));

        service.eliminar(1L);

        verify(repository).delete(seguro);
    }

    @Test
    void eliminar_cuandoNoExiste_debeLanzarExcepcion() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> service.eliminar(1L));
    }

    @Test
    void buscarPorTipo_debeRetornarLista() {
        when(repository.findByTipo("premium")).thenReturn(List.of(seguro(1L, "premium", 1L)));

        assertEquals(1, service.buscarPorTipo("premium").size());
    }

    @Test
    void buscarPorTipo_vacio_debeLanzarExcepcion() {
        when(repository.findByTipo("premium")).thenReturn(List.of());

        assertThrows(RuntimeException.class, () -> service.buscarPorTipo("premium"));
    }

    @Test
    void buscarPorReserva_debeRetornarLista() {
        when(repository.findByIdReserva(1L)).thenReturn(List.of(seguro(1L, "premium", 1L)));

        assertEquals(1, service.buscarPorReserva(1L).size());
    }

    @Test
    void buscarPorReserva_sinSeguroDevuelveListaVacia() {
        when(repository.findByIdReserva(1L)).thenReturn(List.of());

        assertTrue(service.buscarPorReserva(1L).isEmpty());
    }

    @Test
    void buscarPorTipoOrdenado_debeRetornarLista() {
        when(repository.findByTipoOrderByCoberturaDesc("premium")).thenReturn(List.of(seguro(1L, "premium", 1L)));

        assertEquals(1, service.buscarPorTipoOrdenado("premium").size());
    }
}
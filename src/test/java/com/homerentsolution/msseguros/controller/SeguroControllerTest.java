package com.homerentsolution.msseguros.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homerentsolution.msseguros.dto.PlanSeguroDTO;
import com.homerentsolution.msseguros.dto.SeguroRequestDTO;
import com.homerentsolution.msseguros.dto.SeguroResponseDTO;
import com.homerentsolution.msseguros.service.SeguroService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.http.MediaType;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SeguroController.class)
class SeguroControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SeguroService service;

    private SeguroResponseDTO respuesta() {
        SeguroResponseDTO response = new SeguroResponseDTO();
        response.setIdSeguro(1L);
        response.setTipo("premium");
        response.setCobertura(1500000.0);
        response.setNoches(5);
        response.setPrecio(35000.0);
        response.setIdReserva(1L);
        return response;
    }

    private SeguroRequestDTO solicitud(String tipo) {
        SeguroRequestDTO request = new SeguroRequestDTO();
        request.setTipo(tipo);
        request.setIdReserva(1L);
        return request;
    }

    @Test
    void planes_debeRetornarLosPlanes() throws Exception {
        when(service.planes()).thenReturn(List.of(
                new PlanSeguroDTO("basico", "Básico", 500000.0, 3000.0),
                new PlanSeguroDTO("premium", "Premium", 1500000.0, 7000.0)));

        mockMvc.perform(get("/api/v1/seguros/planes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].tipo").value("premium"))
                .andExpect(jsonPath("$[1].precioNoche").value(7000.0));
    }

    @Test
    void misSeguros_pasaLaSesionAlServicio() throws Exception {
        when(service.misSeguros("INQUILINO", "inquilino@duoc.cl")).thenReturn(List.of(respuesta()));

        mockMvc.perform(get("/api/v1/seguros/mis-seguros")
                        .header("X-Usuario-Rol", "INQUILINO")
                        .header("X-Usuario-Correo", "inquilino@duoc.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].precio").value(35000.0));
    }

    @Test
    void listar_debeRetornarStatus200() throws Exception {
        when(service.listar()).thenReturn(List.of(respuesta()));

        mockMvc.perform(get("/api/v1/seguros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSeguro").value(1))
                .andExpect(jsonPath("$[0].tipo").value("premium"));

        verify(service, times(1)).listar();
    }

    @Test
    void buscar_debeRetornarStatus200() throws Exception {
        when(service.buscarPorId(1L)).thenReturn(respuesta());

        mockMvc.perform(get("/api/v1/seguros/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSeguro").value(1))
                .andExpect(jsonPath("$.tipo").value("premium"));
    }

    @Test
    void guardar_debeRetornarStatus201YUsarLaSesion() throws Exception {
        when(service.guardar(any(SeguroRequestDTO.class), eq("INQUILINO"), eq("inquilino@duoc.cl")))
                .thenReturn(respuesta());

        mockMvc.perform(post("/api/v1/seguros")
                        .header("X-Usuario-Rol", "INQUILINO")
                        .header("X-Usuario-Correo", "inquilino@duoc.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solicitud("premium"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSeguro").value(1))
                .andExpect(jsonPath("$.precio").value(35000.0));
    }

    @Test
    void guardar_conDatosInvalidos_debeRetornar400() throws Exception {
        mockMvc.perform(post("/api/v1/seguros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solicitud(""))))
                .andExpect(status().isBadRequest());

        verify(service, never()).guardar(any(), any(), any());
    }

    @Test
    void guardar_siElServicioRechaza_devuelve400ConElMotivo() throws Exception {
        when(service.guardar(any(SeguroRequestDTO.class), any(), any()))
                .thenThrow(new RuntimeException("Esta reserva ya tiene un seguro"));

        mockMvc.perform(post("/api/v1/seguros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solicitud("basico"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Esta reserva ya tiene un seguro"));
    }

    @Test
    void actualizar_debeRetornarStatus200() throws Exception {
        when(service.actualizar(eq(1L), any(SeguroRequestDTO.class))).thenReturn(respuesta());

        mockMvc.perform(put("/api/v1/seguros/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solicitud("premium"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSeguro").value(1));
    }

    @Test
    void eliminar_debeRetornar204() throws Exception {
        doNothing().when(service).eliminar(1L);

        mockMvc.perform(delete("/api/v1/seguros/1"))
                .andExpect(status().isNoContent());

        verify(service).eliminar(1L);
    }

    @Test
    void buscarPorTipo_debeRetornar200() throws Exception {
        when(service.buscarPorTipo("premium")).thenReturn(List.of(respuesta()));

        mockMvc.perform(get("/api/v1/seguros/tipo/premium"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("premium"));
    }

    @Test
    void buscarPorReserva_debeRetornar200() throws Exception {
        when(service.buscarPorReserva(1L)).thenReturn(List.of(respuesta()));

        mockMvc.perform(get("/api/v1/seguros/reserva/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idReserva").value(1));
    }
}
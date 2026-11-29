package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.EspecialidadUseCase;
import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EspecialidadController.class)
@AutoConfigureMockMvc(addFilters = false)
class EspecialidadControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private EspecialidadUseCase useCase;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void crearDevuelve201() throws Exception {
        when(useCase.crear(any())).thenReturn(new Especialidad(1L, "Pediatría", true));

        mockMvc.perform(post("/api/v1/especialidades").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Pediatría\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Pediatría"));
    }

    @Test
    void crearSinNombreDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/especialidades").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"  \"}"))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).crear(any());
    }

    @Test
    void listarYObtenerDevuelven200() throws Exception {
        when(useCase.listarActivas()).thenReturn(List.of(new Especialidad(1L, "Pediatría", true)));
        when(useCase.obtener(1L)).thenReturn(new Especialidad(1L, "Pediatría", true));

        mockMvc.perform(get("/api/v1/especialidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Pediatría"));
        mockMvc.perform(get("/api/v1/especialidades/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizarYEliminar() throws Exception {
        when(useCase.actualizar(eq(1L), any())).thenReturn(new Especialidad(1L, "Cardiología", true));

        mockMvc.perform(put("/api/v1/especialidades/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Cardiología\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Cardiología"));
        mockMvc.perform(delete("/api/v1/especialidades/1"))
                .andExpect(status().isNoContent());
        verify(useCase).eliminar(1L);
    }

    @Test
    void rolesDeEndpoints() {
        Map<String, String> esperados = Map.of(
                "crear", "hasRole('ADMIN')",
                "actualizar", "hasRole('ADMIN')",
                "eliminar", "hasRole('ADMIN')");
        for (Method m : EspecialidadController.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers())) {
                continue;
            }
            PreAuthorize pa = m.getAnnotation(PreAuthorize.class);
            if (esperados.containsKey(m.getName())) {
                assertEquals(esperados.get(m.getName()), pa == null ? null : pa.value(), m.getName());
            } else {
                assertNull(pa, m.getName() + " es para cualquier autenticado");
            }
        }
    }
}

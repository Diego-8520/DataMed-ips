package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.ports.input.CitaUseCase;
import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CitaController.class)
@AutoConfigureMockMvc(addFilters = false)
class CitaControllerTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CitaUseCase useCase;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    private static Cita cita(EstadoCita estado) {
        return new Cita(1L, 5L, 4L, 2L, HORA, estado, estado == EstadoCita.CANCELADA ? "Viaje" : null);
    }

    /** Autenticación como la crea JwtAuthenticationFilter. */
    private static RequestPostProcessor como(String email, String rol) {
        return request -> {
            request.setUserPrincipal(new UsernamePasswordAuthenticationToken(
                    email, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
            return request;
        };
    }

    @Test
    void recepcionCreaCita() throws Exception {
        when(useCase.crear(5L, 4L, 2L, HORA)).thenReturn(cita(EstadoCita.PROGRAMADA));

        mockMvc.perform(post("/api/v1/citas").with(como("rec@x.com", "RECEPCIONISTA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pacienteId":5,"medicoId":4,"especialidadId":2,"fechaHora":"2026-12-01T10:00:00"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.estado").value("PROGRAMADA"))
                .andExpect(jsonPath("$.fechaHora").value("2026-12-01T10:00:00"));
    }

    @Test
    void crearSinFechaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/citas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":5,\"medicoId\":4,\"especialidadId\":2}"))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).crear(any(), any(), any(), any());
    }

    @Test
    void pacienteAgendaParaSi() throws Exception {
        when(useCase.crearParaMi("ana@x.com", 4L, 2L, HORA)).thenReturn(cita(EstadoCita.PROGRAMADA));

        mockMvc.perform(post("/api/v1/citas/mias").with(como("ana@x.com", "PACIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicoId\":4,\"especialidadId\":2,\"fechaHora\":\"2026-12-01T10:00:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pacienteId").value(5));
    }

    @Test
    void agendaDelDiaConFiltros() throws Exception {
        when(useCase.agendaDelDia(LocalDate.of(2026, 12, 1), 4L, null)).thenReturn(List.of(cita(EstadoCita.PROGRAMADA)));

        mockMvc.perform(get("/api/v1/citas").param("fecha", "2026-12-01").param("medicoId", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].medicoId").value(4));
    }

    @Test
    void agendaSinFechaDevuelve400() throws Exception {
        mockMvc.perform(get("/api/v1/citas"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void misCitasPasaElActorReal() throws Exception {
        when(useCase.misCitas(new Actor("luis@x.com", Role.MEDICO), LocalDate.of(2026, 12, 1)))
                .thenReturn(List.of(cita(EstadoCita.PROGRAMADA)));

        mockMvc.perform(get("/api/v1/citas/mias").param("fecha", "2026-12-01").with(como("luis@x.com", "MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void disponibilidadDevuelveBloques() throws Exception {
        when(useCase.disponibilidad(4L, LocalDate.of(2026, 12, 1))).thenReturn(List.of(HORA));

        mockMvc.perform(get("/api/v1/citas/disponibilidad").param("medicoId", "4").param("fecha", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medicoId").value(4))
                .andExpect(jsonPath("$.fecha").value("2026-12-01"))
                .andExpect(jsonPath("$.bloques[0]").value("2026-12-01T10:00:00"));
    }

    @Test
    void obtenerPasaElActor() throws Exception {
        when(useCase.obtener(1L, new Actor("ana@x.com", Role.PACIENTE))).thenReturn(cita(EstadoCita.PROGRAMADA));

        mockMvc.perform(get("/api/v1/citas/1").with(como("ana@x.com", "PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void reasignarSinMedicoMandaNull() throws Exception {
        when(useCase.reasignar(eq(1L), isNull(), eq(HORA.plusHours(1)), eq(new Actor("ana@x.com", Role.PACIENTE))))
                .thenReturn(cita(EstadoCita.PROGRAMADA));

        mockMvc.perform(patch("/api/v1/citas/1/reasignar").with(como("ana@x.com", "PACIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fechaHora\":\"2026-12-01T11:00:00\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void cancelarConMotivo() throws Exception {
        when(useCase.cancelar(1L, "Viaje", new Actor("rec@x.com", Role.RECEPCIONISTA)))
                .thenReturn(cita(EstadoCita.CANCELADA));

        mockMvc.perform(patch("/api/v1/citas/1/cancelar").with(como("rec@x.com", "RECEPCIONISTA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Viaje\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.motivoCancelacion").value("Viaje"));
    }

    @Test
    void cancelarSinMotivoDevuelve400() throws Exception {
        mockMvc.perform(patch("/api/v1/citas/1/cancelar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelarConMotivoMuyLargoDevuelve400() throws Exception {
        mockMvc.perform(patch("/api/v1/citas/1/cancelar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + "x".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void medicoAtiende() throws Exception {
        when(useCase.atender(1L, new Actor("luis@x.com", Role.MEDICO))).thenReturn(cita(EstadoCita.ATENDIDA));

        mockMvc.perform(patch("/api/v1/citas/1/atender").with(como("luis@x.com", "MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ATENDIDA"));
    }

    @Test
    void rolesDeEndpoints() {
        Map<String, String> esperados = Map.of(
                "crear", "hasAnyRole('RECEPCIONISTA','ADMIN')",
                "crearParaMi", "hasRole('PACIENTE')",
                "agenda", "hasAnyRole('RECEPCIONISTA','ADMIN')",
                "misCitas", "hasAnyRole('PACIENTE','MEDICO')",
                "reasignar", "hasAnyRole('RECEPCIONISTA','ADMIN','PACIENTE')",
                "cancelar", "hasAnyRole('RECEPCIONISTA','ADMIN','PACIENTE')",
                "atender", "hasRole('MEDICO')");
        for (Method m : CitaController.class.getDeclaredMethods()) {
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

package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.model.DatosAtencion;
import com.clinica.medica.application.ports.input.HistoriaClinicaUseCase;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.RegistroClinico;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HistoriaClinicaController.class)
@AutoConfigureMockMvc(addFilters = false)
class HistoriaClinicaControllerTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final Actor DR_LUIS = new Actor("luis@x.com", Role.MEDICO);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private HistoriaClinicaUseCase useCase;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    private static RegistroClinico registro() {
        return new RegistroClinico(7L, 1L, 5L, 4L, HORA, "Dolor", null, "Migraña", "G43.9", "Reposo", null,
                HORA.plusMinutes(20), List.of(new NotaAclaratoria(1L, 4L, "Corrige dosis", HORA.plusHours(1))));
    }

    private static RequestPostProcessor como(String email, String rol) {
        return request -> {
            request.setUserPrincipal(new UsernamePasswordAuthenticationToken(
                    email, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
            return request;
        };
    }

    @Test
    void medicoRegistraAtencion() throws Exception {
        DatosAtencion datos = new DatosAtencion("Dolor", null, "Migraña", "G43.9", "Reposo", null);
        when(useCase.registrar(1L, datos, DR_LUIS)).thenReturn(registro());

        mockMvc.perform(post("/api/v1/historia-clinica/citas/1").with(como("luis@x.com", "MEDICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivoConsulta":"Dolor","diagnostico":"Migraña","codigoCie10":"G43.9","tratamiento":"Reposo"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.citaId").value(1))
                .andExpect(jsonPath("$.codigoCie10").value("G43.9"))
                .andExpect(jsonPath("$.notas[0].contenido").value("Corrige dosis"));
    }

    @Test
    void registrarSinDiagnosticoDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/historia-clinica/citas/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoConsulta\":\"Dolor\",\"tratamiento\":\"Reposo\"}"))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).registrar(any(), any(), any());
    }

    @Test
    void textoDemasiadoLargoDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/historia-clinica/citas/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoConsulta\":\"" + "x".repeat(2001)
                                + "\",\"diagnostico\":\"D\",\"tratamiento\":\"T\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historiaDePacienteParaMedico() throws Exception {
        when(useCase.historiaDePaciente(5L, DR_LUIS)).thenReturn(List.of(registro()));

        mockMvc.perform(get("/api/v1/historia-clinica/pacientes/5").with(como("luis@x.com", "MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pacienteId").value(5));
    }

    @Test
    void miHistoriaParaPaciente() throws Exception {
        when(useCase.miHistoria(new Actor("ana@x.com", Role.PACIENTE))).thenReturn(List.of(registro()));

        mockMvc.perform(get("/api/v1/historia-clinica/mia").with(como("ana@x.com", "PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7));
    }

    @Test
    void obtenerRegistro() throws Exception {
        when(useCase.obtener(7L, new Actor("ana@x.com", Role.PACIENTE))).thenReturn(registro());

        mockMvc.perform(get("/api/v1/historia-clinica/7").with(como("ana@x.com", "PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnostico").value("Migraña"));
    }

    @Test
    void agregarNota() throws Exception {
        when(useCase.agregarNota(7L, "Aclara", DR_LUIS)).thenReturn(new NotaAclaratoria(2L, 4L, "Aclara", HORA));

        mockMvc.perform(post("/api/v1/historia-clinica/7/notas").with(como("luis@x.com", "MEDICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Aclara\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.medicoId").value(4));
    }

    @Test
    void notaVaciaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/historia-clinica/7/notas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rolesDeEndpoints() {
        Map<String, String> esperados = Map.of(
                "registrar", "hasRole('MEDICO')",
                "historiaDePaciente", "hasRole('MEDICO')",
                "miHistoria", "hasRole('PACIENTE')",
                "obtener", "hasAnyRole('PACIENTE','MEDICO')",
                "agregarNota", "hasRole('MEDICO')");
        for (Method m : HistoriaClinicaController.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers())) {
                continue;
            }
            PreAuthorize pa = m.getAnnotation(PreAuthorize.class);
            assertEquals(esperados.get(m.getName()), pa == null ? null : pa.value(), m.getName());
        }
        assertNull(esperados.get("noExiste"));
    }
}

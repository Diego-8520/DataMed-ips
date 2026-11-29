package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.model.MedicoDetalle;
import com.clinica.medica.application.ports.input.MedicoUseCase;
import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

@WebMvcTest(MedicoController.class)
@AutoConfigureMockMvc(addFilters = false)
class MedicoControllerTest {
    private static final String DATOS = """
            "tipoDocumento":"CC","numeroDocumento":"123","nombres":"Luis","apellidos":"Gómez",
            "tarjetaProfesional":"TP-01","telefono":"300","especialidadIds":[1]
            """;

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private MedicoUseCase useCase;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    private static MedicoDetalle detalle() {
        return new MedicoDetalle(
                new Medico(4L, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", "300", 9L, Set.of(1L), true),
                List.of(new Especialidad(1L, "Pediatría", true)));
    }

    /** Autenticación como la crea JwtAuthenticationFilter: autoridades con prefijo ROLE_. */
    private static RequestPostProcessor rol(String rol) {
        return request -> {
            request.setUserPrincipal(new UsernamePasswordAuthenticationToken(
                    "luis@x.com", null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
            return request;
        };
    }

    @Test
    void crearDevuelve201ConVistaCompleta() throws Exception {
        when(useCase.crear(any(Medico.class), eq("luis@x.com"))).thenReturn(detalle());

        mockMvc.perform(post("/api/v1/medicos").with(rol("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content("{" + DATOS + ",\"emailUsuario\":\"luis@x.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.numeroDocumento").value("123"))
                .andExpect(jsonPath("$.especialidades[0].nombre").value("Pediatría"));
    }

    @Test
    void crearSinCorreoDeCuentaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/medicos").contentType(MediaType.APPLICATION_JSON)
                        .content("{" + DATOS + "}"))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).crear(any(), any());
    }

    @Test
    void crearSinEspecialidadesDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/medicos").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDocumento":"CC","numeroDocumento":"123","nombres":"Luis","apellidos":"Gómez",
                                 "tarjetaProfesional":"TP-01","especialidadIds":[],"emailUsuario":"luis@x.com"}
                                """))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).crear(any(), any());
    }

    @Test
    void crearConEspecialidadNullDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/medicos").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDocumento":"CC","numeroDocumento":"123","nombres":"Luis","apellidos":"Gómez",
                                 "tarjetaProfesional":"TP-01","especialidadIds":[null],"emailUsuario":"luis@x.com"}
                                """))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).crear(any(), any());
    }

    @Test
    void listarComoPacienteOcultaDocumentoYTelefono() throws Exception {
        when(useCase.listar(1L)).thenReturn(List.of(detalle()));

        mockMvc.perform(get("/api/v1/medicos").param("especialidadId", "1").with(rol("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombres").value("Luis"))
                .andExpect(jsonPath("$[0].tarjetaProfesional").value("TP-01"))
                .andExpect(jsonPath("$[0].numeroDocumento").doesNotExist())
                .andExpect(jsonPath("$[0].tipoDocumento").doesNotExist())
                .andExpect(jsonPath("$[0].telefono").doesNotExist());
    }

    @Test
    void listarComoRecepcionistaMuestraVistaCompleta() throws Exception {
        when(useCase.listar(null)).thenReturn(List.of(detalle()));

        mockMvc.perform(get("/api/v1/medicos").with(rol("RECEPCIONISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroDocumento").value("123"))
                .andExpect(jsonPath("$[0].telefono").value("300"));
    }

    @Test
    void obtenerComoPacienteOcultaDocumento() throws Exception {
        when(useCase.obtener(4L)).thenReturn(detalle());

        mockMvc.perform(get("/api/v1/medicos/4").with(rol("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.numeroDocumento").doesNotExist());
    }

    @Test
    void meDevuelveVistaCompletaDelMedico() throws Exception {
        when(useCase.obtenerPorEmailUsuario("luis@x.com")).thenReturn(detalle());

        mockMvc.perform(get("/api/v1/medicos/me").with(rol("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroDocumento").value("123"));
    }

    @Test
    void actualizarYEliminar() throws Exception {
        when(useCase.actualizar(eq(4L), any(Medico.class))).thenReturn(detalle());

        mockMvc.perform(put("/api/v1/medicos/4").with(rol("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content("{" + DATOS + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
        mockMvc.perform(delete("/api/v1/medicos/4"))
                .andExpect(status().isNoContent());
        verify(useCase).eliminar(4L);
    }

    @Test
    void rolesDeEndpoints() {
        Map<String, String> esperados = Map.of(
                "crear", "hasRole('ADMIN')",
                "actualizar", "hasRole('ADMIN')",
                "eliminar", "hasRole('ADMIN')",
                "me", "hasRole('MEDICO')");
        for (Method m : MedicoController.class.getDeclaredMethods()) {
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

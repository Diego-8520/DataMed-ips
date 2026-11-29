package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.PacienteUseCase;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.TipoDocumento;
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
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PacienteController.class)
@AutoConfigureMockMvc(addFilters = false)
class PacienteControllerTest {
    private static final String BODY = """
            {"tipoDocumento":"CC","numeroDocumento":"123","nombres":"Ana","apellidos":"Pérez",
             "fechaNacimiento":"1990-05-10","telefono":"300","direccion":"Calle 1",
             "email":"ana@x.com","epsId":3}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PacienteUseCase useCase;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private static Paciente paciente(EstadoAfiliacion estado, Long usuarioId) {
        return new Paciente(10L, TipoDocumento.CC, "123", "Ana", "Pérez", LocalDate.of(1990, 5, 10),
                "300", "Calle 1", "ana@x.com", 3L, usuarioId, estado, true);
    }

    @Test
    void crearDevuelve201() throws Exception {
        when(useCase.crear(any(Paciente.class))).thenReturn(paciente(EstadoAfiliacion.ACTIVO, null));

        mockMvc.perform(post("/api/v1/pacientes").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estadoAfiliacion").value("ACTIVO"))
                .andExpect(jsonPath("$.tieneUsuario").value(false));
    }

    @Test
    void crearSinDocumentoDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/pacientes").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tipoDocumento":"CC","nombres":"Ana","apellidos":"Pérez",
                         "fechaNacimiento":"1990-05-10","epsId":3}
                        """))
                .andExpect(status().isBadRequest());

        verify(useCase, never()).crear(any());
    }

    @Test
    void listarSinFiltrosDevuelveActivos() throws Exception {
        when(useCase.listarActivos()).thenReturn(List.of(paciente(EstadoAfiliacion.ACTIVO, null)));

        mockMvc.perform(get("/api/v1/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroDocumento").value("123"));
    }

    @Test
    void buscarPorDocumentoDevuelveListaDeUno() throws Exception {
        when(useCase.buscarPorDocumento(TipoDocumento.CC, "123"))
                .thenReturn(paciente(EstadoAfiliacion.ACTIVO, null));

        mockMvc.perform(get("/api/v1/pacientes").param("tipoDocumento", "CC").param("numeroDocumento", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void buscarConSoloTipoDocumentoDevuelve422() throws Exception {
        mockMvc.perform(get("/api/v1/pacientes").param("tipoDocumento", "CC"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messages[0]")
                        .value("Debe enviar tipoDocumento y numeroDocumento juntos"));
    }

    @Test
    void obtenerDevuelve200() throws Exception {
        when(useCase.obtener(10L)).thenReturn(paciente(EstadoAfiliacion.ACTIVO, 9L));

        mockMvc.perform(get("/api/v1/pacientes/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tieneUsuario").value(true));
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        when(useCase.actualizar(eq(10L), any(Paciente.class))).thenReturn(paciente(EstadoAfiliacion.ACTIVO, null));

        mockMvc.perform(put("/api/v1/pacientes/10").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void cambiarEstadoDevuelve200() throws Exception {
        when(useCase.cambiarEstadoAfiliacion(10L, EstadoAfiliacion.MORA))
                .thenReturn(paciente(EstadoAfiliacion.MORA, null));

        mockMvc.perform(patch("/api/v1/pacientes/10/estado-afiliacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estadoAfiliacion\":\"MORA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoAfiliacion").value("MORA"));
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/v1/pacientes/10"))
                .andExpect(status().isNoContent());

        verify(useCase).eliminar(10L);
    }

    @Test
    void meDevuelveFichaDelUsuario() throws Exception {
        when(useCase.obtenerPorEmailUsuario("ana@x.com")).thenReturn(paciente(EstadoAfiliacion.ACTIVO, 9L));

        mockMvc.perform(get("/api/v1/pacientes/me").principal(() -> "ana@x.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(useCase).obtenerPorEmailUsuario("ana@x.com");
    }

    @Test
    void rolesDeEndpoints() {
        for (Method method : PacienteController.class.getDeclaredMethods()) {
            if (!java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
            assertNotNull(preAuthorize, method.getName() + " debe tener @PreAuthorize");
            String esperado = method.getName().equals("me")
                    ? "hasRole('PACIENTE')"
                    : "hasAnyRole('RECEPCIONISTA','ADMIN')";
            assertEquals(esperado, preAuthorize.value(), method.getName());
        }
        assertEquals(7, Arrays.stream(PacienteController.class.getDeclaredMethods())
                .filter(m -> java.lang.reflect.Modifier.isPublic(m.getModifiers())).count());
    }
}

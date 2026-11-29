package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.PacienteRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.PacienteResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacienteMapperTest {
    private static final LocalDate NACIMIENTO = LocalDate.of(1990, 5, 10);

    private static PacienteRequest request() {
        return new PacienteRequest(TipoDocumento.CC, "123", "Ana", "Pérez", NACIMIENTO,
                "300", "Calle 1", "Ana@X.com", 3L);
    }

    @Test
    void toDomainMapeaCamposSinIdNiUsuario() {
        Paciente p = PacienteMapper.toDomain(request());
        assertNull(p.id());
        assertNull(p.usuarioId());
        assertEquals("ana@x.com", p.email());
        assertEquals(3L, p.epsId());
        assertEquals(TipoDocumento.CC, p.tipoDocumento());
    }

    @Test
    void toDomainConIdAsignaId() {
        assertEquals(5L, PacienteMapper.toDomain(5L, request()).id());
    }

    @Test
    void toResponseIndicaSiTieneUsuario() {
        Paciente conUsuario = new Paciente(5L, TipoDocumento.CC, "123", "Ana", "Pérez", NACIMIENTO,
                "300", "Calle 1", "ana@x.com", 3L, 9L, EstadoAfiliacion.MORA, true);

        PacienteResponse response = PacienteMapper.toResponse(conUsuario);

        assertTrue(response.tieneUsuario());
        assertEquals(EstadoAfiliacion.MORA, response.estadoAfiliacion());
        assertEquals(5L, response.id());
        assertFalse(PacienteMapper.toResponse(conUsuario.conUsuario(null)).tieneUsuario());
    }
}

package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.application.model.MedicoDetalle;
import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MedicoMapperTest {
    private static final MedicoDetalle DETALLE = new MedicoDetalle(
            new Medico(4L, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", "300", 9L, Set.of(1L), true),
            List.of(new Especialidad(1L, "Pediatría", true)));

    @Test
    void toDomainNoAsignaCuenta() {
        Medico m = MedicoMapper.toDomain(new MedicoRequest(TipoDocumento.CC, "123", "Luis", "Gómez",
                "TP-01", "300", Set.of(1L)));
        assertNull(m.id());
        assertNull(m.usuarioId());
        assertEquals(Set.of(1L), m.especialidadIds());
    }

    @Test
    void vistaCompletaIncluyeDocumentoYTelefono() {
        MedicoResponse r = MedicoMapper.toResponse(DETALLE, true);
        assertEquals("123", r.numeroDocumento());
        assertEquals(TipoDocumento.CC, r.tipoDocumento());
        assertEquals("300", r.telefono());
        assertEquals("Pediatría", r.especialidades().get(0).nombre());
    }

    @Test
    void vistaPublicaOcultaDocumentoYTelefono() {
        MedicoResponse r = MedicoMapper.toResponse(DETALLE, false);
        assertNull(r.numeroDocumento());
        assertNull(r.tipoDocumento());
        assertNull(r.telefono());
        assertEquals("TP-01", r.tarjetaProfesional());
    }
}

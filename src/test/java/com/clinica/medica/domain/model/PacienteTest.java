package com.clinica.medica.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacienteTest {

    private static Paciente paciente(String email, EstadoAfiliacion estado, Boolean activo) {
        return new Paciente(1L, TipoDocumento.CC, "123", "Ana", "Pérez",
                LocalDate.of(1990, 5, 10), "3001234567", "Calle 1", email,
                3L, null, estado, activo);
    }

    @Test
    void constructorAplicaDefaults() {
        Paciente p = paciente(null, null, null);
        assertTrue(p.activo());
        assertEquals(EstadoAfiliacion.ACTIVO, p.estadoAfiliacion());
    }

    @Test
    void emailSeNormaliza() {
        assertEquals("ana@x.com", paciente("  Ana@X.COM ", null, true).email());
        assertNull(paciente("   ", null, true).email());
        assertNull(paciente(null, null, true).email());
    }

    @Test
    void copiasCambianSoloSuCampo() {
        Paciente base = paciente("ana@x.com", EstadoAfiliacion.ACTIVO, true);

        Paciente conUsuario = base.conUsuario(9L);
        assertEquals(9L, conUsuario.usuarioId());
        assertEquals(base, new Paciente(conUsuario.id(), conUsuario.tipoDocumento(),
                conUsuario.numeroDocumento(), conUsuario.nombres(), conUsuario.apellidos(),
                conUsuario.fechaNacimiento(), conUsuario.telefono(), conUsuario.direccion(),
                conUsuario.email(), conUsuario.epsId(), null,
                conUsuario.estadoAfiliacion(), conUsuario.activo()));

        Paciente enMora = base.conEstado(EstadoAfiliacion.MORA);
        assertEquals(EstadoAfiliacion.MORA, enMora.estadoAfiliacion());
        assertEquals(base.numeroDocumento(), enMora.numeroDocumento());
        assertTrue(enMora.activo());

        Paciente desactivado = base.desactivado();
        assertFalse(desactivado.activo());
        assertEquals(base.email(), desactivado.email());
        assertEquals(EstadoAfiliacion.ACTIVO, desactivado.estadoAfiliacion());
    }

    @Test
    void nombreCompletoUneNombresYApellidos() {
        assertEquals("Ana Pérez", paciente(null, null, true).nombreCompleto());
    }

    @Test
    void textosDeIdentidadSeRecortan() {
        Paciente p = new Paciente(1L, TipoDocumento.CC, " 1020 ", "  Ana ", " Pérez  ",
                LocalDate.of(1990, 5, 10), null, null, null, 3L, null, null, true);
        assertEquals("1020", p.numeroDocumento());
        assertEquals("Ana", p.nombres());
        assertEquals("Pérez", p.apellidos());
    }

    @Test
    void desactivadoLiberaElUsuarioVinculado() {
        assertNull(paciente(null, null, true).conUsuario(9L).desactivado().usuarioId());
    }
}

package com.clinica.medica.domain.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MedicoTest {
    private static Medico medico(Set<Long> especialidades) {
        return new Medico(1L, TipoDocumento.CC, " 123 ", " Luis ", " Gómez ", " TP-01 ", "300",
                9L, especialidades, null);
    }

    @Test
    void recortaTextosYActivaPorDefecto() {
        Medico m = medico(Set.of(1L));
        assertEquals("123", m.numeroDocumento());
        assertEquals("Luis", m.nombres());
        assertEquals("Gómez", m.apellidos());
        assertEquals("TP-01", m.tarjetaProfesional());
        assertTrue(m.activo());
    }

    @Test
    void especialidadesSonCopiaInmutableYNuncaNull() {
        Set<Long> original = new HashSet<>(Set.of(1L));
        Medico m = medico(original);
        original.add(2L);
        assertEquals(Set.of(1L), m.especialidadIds());
        assertThrows(UnsupportedOperationException.class, () -> m.especialidadIds().add(3L));
        assertEquals(Set.of(), medico(null).especialidadIds());
    }

    @Test
    void desactivadoConservaDatos() {
        Medico m = medico(Set.of(1L)).desactivado();
        assertFalse(m.activo());
        assertEquals(9L, m.usuarioId());
        assertEquals("Luis Gómez", m.nombreCompleto());
    }
}

package com.clinica.medica.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EspecialidadTest {
    @Test
    void recortaNombreYActivaPorDefecto() {
        Especialidad e = new Especialidad(1L, "  Pediatría ", null);
        assertEquals("Pediatría", e.nombre());
        assertTrue(e.activo());
    }

    @Test
    void desactivadaConservaNombre() {
        Especialidad e = new Especialidad(1L, "Pediatría", true).desactivada();
        assertFalse(e.activo());
        assertEquals("Pediatría", e.nombre());
    }
}

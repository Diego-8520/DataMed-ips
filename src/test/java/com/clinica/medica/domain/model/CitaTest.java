package com.clinica.medica.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CitaTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 9, 0);

    private static Cita cita() {
        return new Cita(1L, 5L, 4L, 2L, HORA, null, "  ");
    }

    @Test
    void defaultsProgramadaYMotivoVacioEsNull() {
        assertEquals(EstadoCita.PROGRAMADA, cita().estado());
        assertNull(cita().motivoCancelacion());
        assertTrue(cita().ocupaBloque());
    }

    @Test
    void cancelarGuardaMotivoRecortadoYLiberaBloque() {
        Cita c = cita().cancelar("  Viaje ");
        assertEquals(EstadoCita.CANCELADA, c.estado());
        assertEquals("Viaje", c.motivoCancelacion());
        assertFalse(c.ocupaBloque());
    }

    @Test
    void atenderSigueOcupandoBloque() {
        Cita c = cita().atender();
        assertEquals(EstadoCita.ATENDIDA, c.estado());
        assertTrue(c.ocupaBloque());
    }

    @Test
    void reprogramarCambiaMedicoYHora() {
        Cita c = cita().reprogramar(8L, HORA.plusHours(1));
        assertEquals(8L, c.medicoId());
        assertEquals(HORA.plusHours(1), c.fechaHora());
        assertEquals(2L, c.especialidadId());
        assertEquals(EstadoCita.PROGRAMADA, c.estado());
    }
}

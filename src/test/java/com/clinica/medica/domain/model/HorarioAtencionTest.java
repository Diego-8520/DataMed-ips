package com.clinica.medica.domain.model;

import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HorarioAtencionTest {
    // 2026-12-01 es martes; 2026-12-06 es domingo
    private final HorarioAtencion horario = new HorarioAtencion(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime.of(7, 0), LocalTime.of(17, 0), 30);

    @Test
    void aceptaBloquesDentroDeLaJornada() {
        assertDoesNotThrow(() -> horario.validar(LocalDateTime.of(2026, 12, 1, 7, 0)));
        assertDoesNotThrow(() -> horario.validar(LocalDateTime.of(2026, 12, 1, 16, 30)));
    }

    @Test
    void rechazaDiaSinAtencion() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> horario.validar(LocalDateTime.of(2026, 12, 6, 9, 0)));
        assertEquals("La IPS no atiende ese día", ex.getMessage());
    }

    @Test
    void rechazaHorasFueraDeJornada() {
        ReglaNegocioException antes = assertThrows(ReglaNegocioException.class,
                () -> horario.validar(LocalDateTime.of(2026, 12, 1, 6, 30)));
        assertEquals("La hora está fuera del horario de atención (07:00 - 17:00)", antes.getMessage());
        assertThrows(ReglaNegocioException.class, () -> horario.validar(LocalDateTime.of(2026, 12, 1, 17, 0)));
    }

    @Test
    void rechazaHorasNoAlineadasAlBloque() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> horario.validar(LocalDateTime.of(2026, 12, 1, 9, 15)));
        assertEquals("La hora debe coincidir con un bloque de 30 minutos", ex.getMessage());
        assertThrows(ReglaNegocioException.class, () -> horario.validar(LocalDateTime.of(2026, 12, 1, 9, 0, 1)));
    }

    @Test
    void bloquesDeUnDiaHabil() {
        List<LocalDateTime> bloques = horario.bloques(LocalDate.of(2026, 12, 1));
        assertEquals(20, bloques.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 7, 0), bloques.get(0));
        assertEquals(LocalDateTime.of(2026, 12, 1, 16, 30), bloques.get(19));
    }

    @Test
    void bloquesNoIncluyenUnoQueCruzaMedianoche() {
        HorarioAtencion nocturno = new HorarioAtencion(EnumSet.of(DayOfWeek.TUESDAY),
                LocalTime.of(22, 0), LocalTime.of(23, 59), 30);
        List<LocalDateTime> bloques = nocturno.bloques(LocalDate.of(2026, 12, 1));
        assertEquals(List.of(LocalDateTime.of(2026, 12, 1, 22, 0), LocalDateTime.of(2026, 12, 1, 22, 30),
                LocalDateTime.of(2026, 12, 1, 23, 0)), bloques);
        bloques.forEach(b -> assertDoesNotThrow(() -> nocturno.validar(b)));
    }

    @Test
    void bloquesDeUnDiaSinAtencionVacio() {
        assertEquals(List.of(), horario.bloques(LocalDate.of(2026, 12, 6)));
    }

    @Test
    void configuracionInvalidaFalla() {
        assertThrows(IllegalArgumentException.class, () -> new HorarioAtencion(
                EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(17, 0), LocalTime.of(7, 0), 30));
        assertThrows(IllegalArgumentException.class, () -> new HorarioAtencion(
                EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(7, 0), LocalTime.of(17, 0), 0));
    }
}

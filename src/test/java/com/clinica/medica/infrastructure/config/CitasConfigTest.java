package com.clinica.medica.infrastructure.config;

import com.clinica.medica.domain.model.HorarioAtencion;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CitasConfigTest {
    @Test
    void construyeHorarioYRelojDesdePropiedades() {
        CitasProperties props = new CitasProperties("America/Bogota", 20, LocalTime.of(8, 0),
                LocalTime.of(12, 0), EnumSet.of(DayOfWeek.SATURDAY), 3);
        CitasConfig config = new CitasConfig();

        HorarioAtencion horario = config.horarioAtencion(props);
        Clock clock = config.relojCitas(props);

        assertEquals(new HorarioAtencion(EnumSet.of(DayOfWeek.SATURDAY), LocalTime.of(8, 0),
                LocalTime.of(12, 0), 20), horario);
        assertEquals(ZoneId.of("America/Bogota"), clock.getZone());
        assertEquals(3, config.politicaCitas(props).horasMinimasCambioPaciente());
    }

    @Test
    void propiedadesTienenValoresPorDefecto() {
        CitasProperties props = new CitasProperties(null, null, null, null, null, null);
        assertEquals("America/Bogota", props.zona());
        assertEquals(30, props.duracionMinutos());
        assertEquals(LocalTime.of(7, 0), props.horaInicio());
        assertEquals(LocalTime.of(17, 0), props.horaFin());
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), props.dias());
        assertEquals(2, props.horasMinimasCambioPaciente());
    }
}

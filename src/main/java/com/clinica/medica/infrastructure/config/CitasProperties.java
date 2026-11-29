package com.clinica.medica.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

@ConfigurationProperties(prefix = "app.citas")
public record CitasProperties(
        String zona,
        Integer duracionMinutos,
        LocalTime horaInicio,
        LocalTime horaFin,
        Set<DayOfWeek> dias,
        Integer horasMinimasCambioPaciente) {

    public CitasProperties {
        zona = zona == null || zona.isBlank() ? "America/Bogota" : zona;
        duracionMinutos = duracionMinutos == null ? 30 : duracionMinutos;
        horaInicio = horaInicio == null ? LocalTime.of(7, 0) : horaInicio;
        horaFin = horaFin == null ? LocalTime.of(17, 0) : horaFin;
        dias = dias == null || dias.isEmpty() ? EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY) : dias;
        horasMinimasCambioPaciente = horasMinimasCambioPaciente == null ? 2 : horasMinimasCambioPaciente;
    }
}

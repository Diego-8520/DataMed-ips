package com.clinica.medica.domain.model;

import com.clinica.medica.domain.exceptions.ReglaNegocioException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public record HorarioAtencion(Set<DayOfWeek> dias, LocalTime inicio, LocalTime fin, int duracionMinutos) {

    public HorarioAtencion {
        if (duracionMinutos <= 0) {
            throw new IllegalArgumentException("La duración del bloque debe ser positiva");
        }
        if (inicio == null || fin == null || !inicio.isBefore(fin)) {
            throw new IllegalArgumentException("La hora de inicio debe ser anterior a la de fin");
        }
        dias = dias == null || dias.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(dias));
    }

    public void validar(LocalDateTime fechaHora) {
        if (!dias.contains(fechaHora.getDayOfWeek())) {
            throw new ReglaNegocioException("La IPS no atiende ese día");
        }
        LocalTime hora = fechaHora.toLocalTime();
        if (hora.isBefore(inicio) || hora.plusMinutes(duracionMinutos).isAfter(fin)
                || hora.plusMinutes(duracionMinutos).isBefore(hora)) {
            throw new ReglaNegocioException(
                    "La hora está fuera del horario de atención (" + inicio + " - " + fin + ")");
        }
        long minutosDesdeInicio = Duration.between(inicio, hora).toMinutes();
        if (hora.getSecond() != 0 || hora.getNano() != 0 || minutosDesdeInicio % duracionMinutos != 0) {
            throw new ReglaNegocioException("La hora debe coincidir con un bloque de " + duracionMinutos + " minutos");
        }
    }

    public List<LocalDateTime> bloques(LocalDate fecha) {
        List<LocalDateTime> bloques = new ArrayList<>();
        if (!dias.contains(fecha.getDayOfWeek())) {
            return bloques;
        }
        LocalTime h = inicio;
        while (true) {
            LocalTime siguiente = h.plusMinutes(duracionMinutos);
            if (siguiente.isBefore(h) || siguiente.isAfter(fin)) {
                break;
            }
            bloques.add(fecha.atTime(h));
            if (siguiente.equals(fin)) {
                break;
            }
            h = siguiente;
        }
        return bloques;
    }
}

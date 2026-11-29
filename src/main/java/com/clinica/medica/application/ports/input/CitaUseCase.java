package com.clinica.medica.application.ports.input;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.domain.model.Cita;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface CitaUseCase {
    /** Personal agenda para cualquier paciente. */
    Cita crear(Long pacienteId, Long medicoId, Long especialidadId, LocalDateTime fechaHora);
    /** El paciente autenticado agenda para sí mismo. */
    Cita crearParaMi(String email, Long medicoId, Long especialidadId, LocalDateTime fechaHora);
    Cita reasignar(Long id, Long medicoId, LocalDateTime fechaHora, Actor actor);
    Cita cancelar(Long id, String motivo, Actor actor);
    Cita atender(Long id, Actor actor);
    Cita obtener(Long id, Actor actor);
    List<Cita> misCitas(Actor actor, LocalDate fecha);
    List<Cita> agendaDelDia(LocalDate fecha, Long medicoId, Long pacienteId);
    List<LocalDateTime> disponibilidad(Long medicoId, LocalDate fecha);
}

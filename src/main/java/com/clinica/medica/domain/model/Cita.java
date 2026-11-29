package com.clinica.medica.domain.model;

import java.time.LocalDateTime;

public record Cita(
        Long id,
        Long pacienteId,
        Long medicoId,
        Long especialidadId,
        LocalDateTime fechaHora,
        EstadoCita estado,
        String motivoCancelacion) {

    public Cita {
        estado = estado == null ? EstadoCita.PROGRAMADA : estado;
        motivoCancelacion = motivoCancelacion == null || motivoCancelacion.isBlank()
                ? null : motivoCancelacion.trim();
    }

    public boolean ocupaBloque() {
        return estado != EstadoCita.CANCELADA;
    }

    public Cita cancelar(String motivo) {
        return new Cita(id, pacienteId, medicoId, especialidadId, fechaHora, EstadoCita.CANCELADA, motivo);
    }

    public Cita atender() {
        return new Cita(id, pacienteId, medicoId, especialidadId, fechaHora, EstadoCita.ATENDIDA, motivoCancelacion);
    }

    public Cita reprogramar(Long nuevoMedicoId, LocalDateTime nuevaFechaHora) {
        return new Cita(id, pacienteId, nuevoMedicoId, especialidadId, nuevaFechaHora, estado, motivoCancelacion);
    }
}

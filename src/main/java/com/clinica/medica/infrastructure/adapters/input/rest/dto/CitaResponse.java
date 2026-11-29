package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import com.clinica.medica.domain.model.EstadoCita;

import java.time.LocalDateTime;

public record CitaResponse(
        Long id,
        Long pacienteId,
        Long medicoId,
        Long especialidadId,
        LocalDateTime fechaHora,
        EstadoCita estado,
        String motivoCancelacion) {}

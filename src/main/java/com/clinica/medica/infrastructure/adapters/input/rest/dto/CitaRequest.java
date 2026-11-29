package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CitaRequest(
        @NotNull(message = "El paciente es obligatorio") Long pacienteId,
        @NotNull(message = "El médico es obligatorio") Long medicoId,
        @NotNull(message = "La especialidad es obligatoria") Long especialidadId,
        @NotNull(message = "La fecha y hora son obligatorias") LocalDateTime fechaHora) {}

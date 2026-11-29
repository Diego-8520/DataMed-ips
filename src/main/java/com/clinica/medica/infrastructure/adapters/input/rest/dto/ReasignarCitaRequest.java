package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** medicoId opcional: si se omite se conserva el médico actual. */
public record ReasignarCitaRequest(
        Long medicoId,
        @NotNull(message = "La nueva fecha y hora son obligatorias") LocalDateTime fechaHora) {}

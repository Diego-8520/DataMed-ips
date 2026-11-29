package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelarCitaRequest(@NotBlank(message = "El motivo es obligatorio") String motivo) {}

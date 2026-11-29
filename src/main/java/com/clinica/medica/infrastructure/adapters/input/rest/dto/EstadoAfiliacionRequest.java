package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import jakarta.validation.constraints.NotNull;

public record EstadoAfiliacionRequest(
        @NotNull(message = "El estado de afiliación es obligatorio") EstadoAfiliacion estadoAfiliacion) {}

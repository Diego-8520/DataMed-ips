package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotaAclaratoriaRequest(
        @NotBlank(message = "El contenido es obligatorio")
        @Size(max = 2000, message = "La nota admite máximo 2000 caracteres") String contenido) {}

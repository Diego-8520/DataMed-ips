package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record EspecialidadRequest(@NotBlank(message = "El nombre es obligatorio") String nombre) {}

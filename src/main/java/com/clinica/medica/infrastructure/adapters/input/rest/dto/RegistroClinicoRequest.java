package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroClinicoRequest(
        @NotBlank(message = "El motivo de consulta es obligatorio")
        @Size(max = 2000, message = "El motivo de consulta admite máximo 2000 caracteres") String motivoConsulta,
        @Size(max = 4000, message = "El examen físico admite máximo 4000 caracteres") String examenFisico,
        @NotBlank(message = "El diagnóstico es obligatorio")
        @Size(max = 2000, message = "El diagnóstico admite máximo 2000 caracteres") String diagnostico,
        @Size(max = 10, message = "El código CIE-10 admite máximo 10 caracteres") String codigoCie10,
        @NotBlank(message = "El tratamiento es obligatorio")
        @Size(max = 2000, message = "El tratamiento admite máximo 2000 caracteres") String tratamiento,
        @Size(max = 4000, message = "Las observaciones admiten máximo 4000 caracteres") String observaciones) {}

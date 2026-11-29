package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import com.clinica.medica.domain.model.TipoDocumento;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MedicoResponse(
        Long id,
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidos,
        String tarjetaProfesional,
        String telefono,
        List<EspecialidadResponse> especialidades,
        Boolean activo) {}

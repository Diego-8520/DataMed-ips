package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.EspecialidadRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.EspecialidadResponse;

public final class EspecialidadMapper {
    private EspecialidadMapper() {}

    public static Especialidad toDomain(EspecialidadRequest request) {
        return new Especialidad(null, request.nombre(), true);
    }

    public static EspecialidadResponse toResponse(Especialidad e) {
        return new EspecialidadResponse(e.id(), e.nombre(), e.activo());
    }
}

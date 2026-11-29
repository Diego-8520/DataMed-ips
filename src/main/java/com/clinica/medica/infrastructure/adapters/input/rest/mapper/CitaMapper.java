package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.CitaResponse;

public final class CitaMapper {
    private CitaMapper() {}

    public static CitaResponse toResponse(Cita c) {
        return new CitaResponse(c.id(), c.pacienteId(), c.medicoId(), c.especialidadId(), c.fechaHora(),
                c.estado(), c.motivoCancelacion());
    }
}

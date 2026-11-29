package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.PacienteRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.PacienteResponse;

public final class PacienteMapper {
    private PacienteMapper() {}

    public static Paciente toDomain(PacienteRequest request) {
        return toDomain(null, request);
    }

    public static Paciente toDomain(Long id, PacienteRequest r) {
        return new Paciente(id, r.tipoDocumento(), r.numeroDocumento(), r.nombres(), r.apellidos(),
                r.fechaNacimiento(), r.telefono(), r.direccion(), r.email(), r.epsId(),
                null, null, true);
    }

    public static PacienteResponse toResponse(Paciente p) {
        return new PacienteResponse(p.id(), p.tipoDocumento(), p.numeroDocumento(), p.nombres(),
                p.apellidos(), p.fechaNacimiento(), p.telefono(), p.direccion(), p.email(),
                p.epsId(), p.estadoAfiliacion(), p.usuarioId() != null, p.activo());
    }
}

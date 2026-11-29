package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.application.model.MedicoDetalle;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoResponse;

public final class MedicoMapper {
    private MedicoMapper() {}

    public static Medico toDomain(MedicoRequest r) {
        return new Medico(null, r.tipoDocumento(), r.numeroDocumento(), r.nombres(), r.apellidos(),
                r.tarjetaProfesional(), r.telefono(), null, r.especialidadIds(), true);
    }

    /**
     * @param vistaCompleta true para personal (ADMIN/RECEPCIONISTA) y el propio médico;
     *                      false oculta documento y teléfono.
     */
    public static MedicoResponse toResponse(MedicoDetalle detalle, boolean vistaCompleta) {
        Medico m = detalle.medico();
        return new MedicoResponse(
                m.id(),
                vistaCompleta ? m.tipoDocumento() : null,
                vistaCompleta ? m.numeroDocumento() : null,
                m.nombres(),
                m.apellidos(),
                m.tarjetaProfesional(),
                vistaCompleta ? m.telefono() : null,
                detalle.especialidades().stream().map(EspecialidadMapper::toResponse).toList(),
                m.activo());
    }
}

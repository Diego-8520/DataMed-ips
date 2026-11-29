package com.clinica.medica.infrastructure.adapters.input.rest.mapper;

import com.clinica.medica.application.model.DatosAtencion;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.RegistroClinico;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.NotaAclaratoriaResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.RegistroClinicoRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.RegistroClinicoResponse;

public final class HistoriaClinicaMapper {
    private HistoriaClinicaMapper() {}

    public static DatosAtencion toDatos(RegistroClinicoRequest r) {
        return new DatosAtencion(r.motivoConsulta(), r.examenFisico(), r.diagnostico(), r.codigoCie10(),
                r.tratamiento(), r.observaciones());
    }

    public static RegistroClinicoResponse toResponse(RegistroClinico r) {
        return new RegistroClinicoResponse(r.id(), r.citaId(), r.pacienteId(), r.medicoId(), r.fechaAtencion(),
                r.motivoConsulta(), r.examenFisico(), r.diagnostico(), r.codigoCie10(), r.tratamiento(),
                r.observaciones(), r.creadoEn(), r.notas().stream().map(HistoriaClinicaMapper::toResponse).toList());
    }

    public static NotaAclaratoriaResponse toResponse(NotaAclaratoria n) {
        return new NotaAclaratoriaResponse(n.id(), n.medicoId(), n.contenido(), n.creadoEn());
    }
}

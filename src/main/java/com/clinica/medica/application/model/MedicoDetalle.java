package com.clinica.medica.application.model;

import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.domain.model.Medico;

import java.util.List;

public record MedicoDetalle(Medico medico, List<Especialidad> especialidades) {
    public MedicoDetalle {
        especialidades = List.copyOf(especialidades);
    }
}

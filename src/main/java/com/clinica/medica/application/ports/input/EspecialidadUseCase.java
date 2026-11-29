package com.clinica.medica.application.ports.input;

import com.clinica.medica.domain.model.Especialidad;

import java.util.List;

public interface EspecialidadUseCase {
    Especialidad crear(Especialidad especialidad);
    List<Especialidad> listarActivas();
    Especialidad obtener(Long id);
    Especialidad actualizar(Long id, Especialidad especialidad);
    void eliminar(Long id);
}

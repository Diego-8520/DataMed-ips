package com.clinica.medica.application.ports.output;

import com.clinica.medica.domain.model.Especialidad;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EspecialidadRepositoryPort {
    Especialidad guardar(Especialidad especialidad);
    Optional<Especialidad> buscarPorId(Long id);
    List<Especialidad> listarActivas();
    List<Especialidad> buscarPorIds(Collection<Long> ids);
    boolean existeActivaPorNombre(String nombre, Long excluirId);
}

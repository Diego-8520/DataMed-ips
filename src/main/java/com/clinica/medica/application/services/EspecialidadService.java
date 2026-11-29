package com.clinica.medica.application.services;

import com.clinica.medica.application.ports.input.EspecialidadUseCase;
import com.clinica.medica.application.ports.output.EspecialidadRepositoryPort;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Especialidad;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EspecialidadService implements EspecialidadUseCase {
    private final EspecialidadRepositoryPort repository;

    public EspecialidadService(EspecialidadRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Especialidad crear(Especialidad especialidad) {
        validarNombreUnico(especialidad.nombre(), null);
        return repository.guardar(new Especialidad(null, especialidad.nombre(), true));
    }

    @Override
    public List<Especialidad> listarActivas() {
        return repository.listarActivas();
    }

    @Override
    public Especialidad obtener(Long id) {
        return repository.buscarPorId(id)
                .filter(Especialidad::activo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Especialidad no encontrada: " + id));
    }

    @Override
    public Especialidad actualizar(Long id, Especialidad especialidad) {
        obtener(id);
        validarNombreUnico(especialidad.nombre(), id);
        return repository.guardar(new Especialidad(id, especialidad.nombre(), true));
    }

    @Override
    public void eliminar(Long id) {
        repository.guardar(obtener(id).desactivada());
    }

    private void validarNombreUnico(String nombre, Long excluirId) {
        if (repository.existeActivaPorNombre(nombre, excluirId)) {
            throw new ReglaNegocioException("Ya existe una especialidad activa con el nombre " + nombre);
        }
    }
}

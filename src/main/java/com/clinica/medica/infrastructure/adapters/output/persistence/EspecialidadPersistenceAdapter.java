package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.EspecialidadRepositoryPort;
import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class EspecialidadPersistenceAdapter implements EspecialidadRepositoryPort {
    private final EspecialidadJpaRepository repository;

    public EspecialidadPersistenceAdapter(EspecialidadJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Especialidad guardar(Especialidad e) {
        return toDomain(repository.save(new EspecialidadEntity(e.id(), e.nombre(), e.activo())));
    }

    @Override
    public Optional<Especialidad> buscarPorId(Long id) {
        return repository.findById(id).map(EspecialidadPersistenceAdapter::toDomain);
    }

    @Override
    public List<Especialidad> listarActivas() {
        return repository.findAllByActivoTrueOrderByNombreAsc().stream()
                .map(EspecialidadPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Especialidad> buscarPorIds(Collection<Long> ids) {
        return repository.findAllById(ids).stream().map(EspecialidadPersistenceAdapter::toDomain).toList();
    }

    @Override
    public boolean existeActivaPorNombre(String nombre, Long excluirId) {
        return excluirId == null
                ? repository.existsByNombreIgnoreCaseAndActivoTrue(nombre)
                : repository.existsByNombreIgnoreCaseAndActivoTrueAndIdNot(nombre, excluirId);
    }

    static Especialidad toDomain(EspecialidadEntity e) {
        return new Especialidad(e.getId(), e.getNombre(), e.getActivo());
    }
}

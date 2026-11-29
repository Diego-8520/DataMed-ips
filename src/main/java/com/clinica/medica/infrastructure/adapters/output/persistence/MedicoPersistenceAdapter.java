package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.MedicoRepositoryPort;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.MedicoEntity;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class MedicoPersistenceAdapter implements MedicoRepositoryPort {
    private final MedicoJpaRepository repository;
    private final UsuarioJpaRepository usuarioRepository;
    private final EspecialidadJpaRepository especialidadRepository;

    public MedicoPersistenceAdapter(
            MedicoJpaRepository repository,
            UsuarioJpaRepository usuarioRepository,
            EspecialidadJpaRepository especialidadRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.especialidadRepository = especialidadRepository;
    }

    @Override
    public Medico guardar(Medico m) {
        MedicoEntity entity = new MedicoEntity(m.id(), m.tipoDocumento(), m.numeroDocumento(), m.nombres(),
                m.apellidos(), m.tarjetaProfesional(), m.telefono(),
                usuarioRepository.getReferenceById(m.usuarioId()),
                new HashSet<>(especialidadRepository.findAllById(m.especialidadIds())),
                m.activo());
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<Medico> buscarPorId(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Medico> listarActivos() {
        return repository.findAllByActivoTrue().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Medico> listarActivosPorEspecialidad(Long especialidadId) {
        return repository.findDistinctByActivoTrueAndEspecialidades_Id(especialidadId).stream()
                .map(this::toDomain).toList();
    }

    @Override
    public boolean existeActivoPorDocumento(TipoDocumento tipo, String numero, Long excluirId) {
        return excluirId == null
                ? repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue(tipo, numero)
                : repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot(tipo, numero, excluirId);
    }

    @Override
    public boolean existeActivoPorTarjeta(String tarjetaProfesional, Long excluirId) {
        return excluirId == null
                ? repository.existsByTarjetaProfesionalIgnoreCaseAndActivoTrue(tarjetaProfesional)
                : repository.existsByTarjetaProfesionalIgnoreCaseAndActivoTrueAndIdNot(tarjetaProfesional, excluirId);
    }

    @Override
    public Optional<Medico> buscarActivoPorUsuarioId(Long usuarioId) {
        return repository.findByUsuario_IdAndActivoTrue(usuarioId).map(this::toDomain);
    }

    @Override
    public boolean existeActivoConEspecialidad(Long especialidadId) {
        return repository.existsByActivoTrueAndEspecialidades_Id(especialidadId);
    }

    private Medico toDomain(MedicoEntity e) {
        return new Medico(e.getId(), e.getTipoDocumento(), e.getNumeroDocumento(), e.getNombres(),
                e.getApellidos(), e.getTarjetaProfesional(), e.getTelefono(), e.getUsuario().getId(),
                e.getEspecialidades().stream().map(EspecialidadEntity::getId).collect(Collectors.toSet()),
                e.getActivo());
    }
}

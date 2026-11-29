package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.PacienteEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PacientePersistenceAdapter implements PacienteRepositoryPort {
    private final PacienteJpaRepository repository;
    private final EpsJpaRepository epsRepository;
    private final UsuarioJpaRepository usuarioRepository;

    public PacientePersistenceAdapter(
            PacienteJpaRepository repository,
            EpsJpaRepository epsRepository,
            UsuarioJpaRepository usuarioRepository) {
        this.repository = repository;
        this.epsRepository = epsRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Paciente guardar(Paciente paciente) {
        return toDomain(repository.save(toEntity(paciente)));
    }

    @Override
    public Optional<Paciente> buscarPorId(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Paciente> listarActivos() {
        return repository.findAllByActivoTrue().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Paciente> buscarActivoPorDocumento(TipoDocumento tipo, String numero) {
        return repository.findByTipoDocumentoAndNumeroDocumentoAndActivoTrue(tipo, numero)
                .map(this::toDomain);
    }

    @Override
    public boolean existeActivoPorDocumento(TipoDocumento tipo, String numero, Long excluirId) {
        return excluirId == null
                ? repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue(tipo, numero)
                : repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot(
                        tipo, numero, excluirId);
    }

    @Override
    public boolean existeActivoPorEmail(String email, Long excluirId) {
        return excluirId == null
                ? repository.existsByEmailAndActivoTrue(email)
                : repository.existsByEmailAndActivoTrueAndIdNot(email, excluirId);
    }

    @Override
    public Optional<Paciente> buscarActivoPorEmailSinUsuario(String email) {
        return repository.findFirstByEmailAndActivoTrueAndUsuarioIsNull(email).map(this::toDomain);
    }

    @Override
    public Optional<Paciente> buscarActivoPorUsuarioId(Long usuarioId) {
        return repository.findByUsuario_IdAndActivoTrue(usuarioId).map(this::toDomain);
    }

    private PacienteEntity toEntity(Paciente p) {
        UsuarioEntity usuario = p.usuarioId() == null
                ? null
                : usuarioRepository.getReferenceById(p.usuarioId());
        return new PacienteEntity(p.id(), p.tipoDocumento(), p.numeroDocumento(), p.nombres(),
                p.apellidos(), p.fechaNacimiento(), p.telefono(), p.direccion(), p.email(),
                epsRepository.getReferenceById(p.epsId()), usuario, p.estadoAfiliacion(), p.activo());
    }

    private Paciente toDomain(PacienteEntity e) {
        return new Paciente(e.getId(), e.getTipoDocumento(), e.getNumeroDocumento(), e.getNombres(),
                e.getApellidos(), e.getFechaNacimiento(), e.getTelefono(), e.getDireccion(),
                e.getEmail(), e.getEps().getId(),
                e.getUsuario() == null ? null : e.getUsuario().getId(),
                e.getEstadoAfiliacion(), e.getActivo());
    }
}

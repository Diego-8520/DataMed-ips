package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.RegistroClinicoRepositoryPort;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.RegistroClinico;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.NotaAclaratoriaEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.RegistroClinicoEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class RegistroClinicoPersistenceAdapter implements RegistroClinicoRepositoryPort {
    private final RegistroClinicoJpaRepository repository;
    private final NotaAclaratoriaJpaRepository notaRepository;
    private final CitaJpaRepository citaRepository;
    private final PacienteJpaRepository pacienteRepository;
    private final MedicoJpaRepository medicoRepository;

    public RegistroClinicoPersistenceAdapter(
            RegistroClinicoJpaRepository repository,
            NotaAclaratoriaJpaRepository notaRepository,
            CitaJpaRepository citaRepository,
            PacienteJpaRepository pacienteRepository,
            MedicoJpaRepository medicoRepository) {
        this.repository = repository;
        this.notaRepository = notaRepository;
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
    }

    @Override
    public RegistroClinico guardar(RegistroClinico r) {
        if (r.id() != null) {
            throw new IllegalArgumentException("Los registros clínicos no se modifican; use una nota aclaratoria");
        }
        RegistroClinicoEntity entity = new RegistroClinicoEntity(r.id(),
                citaRepository.getReferenceById(r.citaId()),
                pacienteRepository.getReferenceById(r.pacienteId()),
                medicoRepository.getReferenceById(r.medicoId()),
                r.fechaAtencion(), r.motivoConsulta(), r.examenFisico(), r.diagnostico(), r.codigoCie10(),
                r.tratamiento(), r.observaciones(), r.creadoEn());
        return toDomain(repository.save(entity), List.of());
    }

    @Override
    public Optional<RegistroClinico> buscarPorId(Long id) {
        return repository.findById(id).map(e -> toDomain(e,
                notaRepository.findByRegistro_IdOrderByCreadoEnAsc(id).stream()
                        .map(RegistroClinicoPersistenceAdapter::toDomain).toList()));
    }

    @Override
    public boolean existePorCita(Long citaId) {
        return repository.existsByCita_Id(citaId);
    }

    @Override
    public List<RegistroClinico> listarPorPaciente(Long pacienteId) {
        List<RegistroClinicoEntity> registros = repository.findByPaciente_IdOrderByFechaAtencionDesc(pacienteId);
        if (registros.isEmpty()) {
            return List.of();
        }
        Map<Long, List<NotaAclaratoria>> notasPorRegistro = notaRepository
                .findByRegistro_IdInOrderByCreadoEnAsc(registros.stream().map(RegistroClinicoEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(n -> n.getRegistro().getId(),
                        Collectors.mapping(RegistroClinicoPersistenceAdapter::toDomain, Collectors.toList())));
        return registros.stream()
                .map(e -> toDomain(e, notasPorRegistro.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    @Override
    public NotaAclaratoria agregarNota(Long registroId, NotaAclaratoria nota) {
        NotaAclaratoriaEntity entity = new NotaAclaratoriaEntity(null, repository.getReferenceById(registroId),
                medicoRepository.getReferenceById(nota.medicoId()), nota.contenido(), nota.creadoEn());
        return toDomain(notaRepository.save(entity));
    }

    private static RegistroClinico toDomain(RegistroClinicoEntity e, List<NotaAclaratoria> notas) {
        return new RegistroClinico(e.getId(), e.getCita().getId(), e.getPaciente().getId(), e.getMedico().getId(),
                e.getFechaAtencion(), e.getMotivoConsulta(), e.getExamenFisico(), e.getDiagnostico(),
                e.getCodigoCie10(), e.getTratamiento(), e.getObservaciones(), e.getCreadoEn(), notas);
    }

    private static NotaAclaratoria toDomain(NotaAclaratoriaEntity n) {
        return new NotaAclaratoria(n.getId(), n.getMedico().getId(), n.getContenido(), n.getCreadoEn());
    }
}

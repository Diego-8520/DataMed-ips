package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.CitaRepositoryPort;
import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.CitaEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class CitaPersistenceAdapter implements CitaRepositoryPort {
    private static final Set<EstadoCita> OCUPAN_BLOQUE = Set.of(EstadoCita.PROGRAMADA, EstadoCita.ATENDIDA);

    private final CitaJpaRepository repository;
    private final PacienteJpaRepository pacienteRepository;
    private final MedicoJpaRepository medicoRepository;
    private final EspecialidadJpaRepository especialidadRepository;

    public CitaPersistenceAdapter(
            CitaJpaRepository repository,
            PacienteJpaRepository pacienteRepository,
            MedicoJpaRepository medicoRepository,
            EspecialidadJpaRepository especialidadRepository) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.especialidadRepository = especialidadRepository;
    }

    @Override
    public Cita guardar(Cita c) {
        CitaEntity entity = new CitaEntity(c.id(),
                pacienteRepository.getReferenceById(c.pacienteId()),
                medicoRepository.getReferenceById(c.medicoId()),
                especialidadRepository.getReferenceById(c.especialidadId()),
                c.fechaHora(), c.estado(), c.motivoCancelacion());
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<Cita> buscarPorId(Long id) {
        return repository.findById(id).map(CitaPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Cita> buscarParaActualizar(Long id) {
        return repository.findByIdParaActualizar(id).map(CitaPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existenProgramadasDeMedico(Long medicoId) {
        return repository.existsByMedico_IdAndEstado(medicoId, EstadoCita.PROGRAMADA);
    }

    @Override
    public boolean existenProgramadasDePaciente(Long pacienteId) {
        return repository.existsByPaciente_IdAndEstado(pacienteId, EstadoCita.PROGRAMADA);
    }

    @Override
    public boolean existeRelacionMedicoPaciente(Long medicoId, Long pacienteId) {
        return repository.existsByMedico_IdAndPaciente_IdAndEstadoIn(medicoId, pacienteId, OCUPAN_BLOQUE);
    }

    @Override
    public boolean medicoOcupado(Long medicoId, LocalDateTime fechaHora, Long excluirId) {
        return excluirId == null
                ? repository.existsByMedico_IdAndFechaHoraAndEstadoIn(medicoId, fechaHora, OCUPAN_BLOQUE)
                : repository.existsByMedico_IdAndFechaHoraAndEstadoInAndIdNot(medicoId, fechaHora, OCUPAN_BLOQUE, excluirId);
    }

    @Override
    public boolean pacienteOcupado(Long pacienteId, LocalDateTime fechaHora, Long excluirId) {
        return excluirId == null
                ? repository.existsByPaciente_IdAndFechaHoraAndEstadoIn(pacienteId, fechaHora, OCUPAN_BLOQUE)
                : repository.existsByPaciente_IdAndFechaHoraAndEstadoInAndIdNot(
                        pacienteId, fechaHora, OCUPAN_BLOQUE, excluirId);
    }

    @Override
    public List<Cita> listarEntre(LocalDateTime desde, LocalDateTime hasta) {
        return repository.findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraAsc(desde, hasta)
                .stream().map(CitaPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Cita> listarPorPaciente(Long pacienteId) {
        return repository.findByPaciente_IdOrderByFechaHoraDesc(pacienteId).stream()
                .map(CitaPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Cita> listarPorMedico(Long medicoId) {
        return repository.findByMedico_IdOrderByFechaHoraAsc(medicoId).stream()
                .map(CitaPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<LocalDateTime> bloquesOcupadosMedico(Long medicoId, LocalDateTime desde, LocalDateTime hasta) {
        return repository.findByMedico_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThanAndEstadoIn(
                        medicoId, desde, hasta, OCUPAN_BLOQUE)
                .stream().map(CitaEntity::getFechaHora).toList();
    }

    private static Cita toDomain(CitaEntity e) {
        return new Cita(e.getId(), e.getPaciente().getId(), e.getMedico().getId(), e.getEspecialidad().getId(),
                e.getFechaHora(), e.getEstado(), e.getMotivoCancelacion());
    }
}

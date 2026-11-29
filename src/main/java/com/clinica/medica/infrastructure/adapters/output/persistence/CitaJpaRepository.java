package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.CitaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CitaJpaRepository extends JpaRepository<CitaEntity, Long> {
    boolean existsByMedico_IdAndFechaHoraAndEstadoIn(Long medicoId, LocalDateTime fechaHora, Collection<EstadoCita> estados);
    boolean existsByMedico_IdAndFechaHoraAndEstadoInAndIdNot(
            Long medicoId, LocalDateTime fechaHora, Collection<EstadoCita> estados, Long id);
    boolean existsByPaciente_IdAndFechaHoraAndEstadoIn(Long pacienteId, LocalDateTime fechaHora, Collection<EstadoCita> estados);
    boolean existsByPaciente_IdAndFechaHoraAndEstadoInAndIdNot(
            Long pacienteId, LocalDateTime fechaHora, Collection<EstadoCita> estados, Long id);
    List<CitaEntity> findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraAsc(
            LocalDateTime desde, LocalDateTime hasta);
    List<CitaEntity> findByPaciente_IdOrderByFechaHoraDesc(Long pacienteId);
    List<CitaEntity> findByMedico_IdOrderByFechaHoraAsc(Long medicoId);
    List<CitaEntity> findByMedico_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThanAndEstadoIn(
            Long medicoId, LocalDateTime desde, LocalDateTime hasta, Collection<EstadoCita> estados);
}

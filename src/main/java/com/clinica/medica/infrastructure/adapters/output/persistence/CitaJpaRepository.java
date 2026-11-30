package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.CitaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CitaJpaRepository extends JpaRepository<CitaEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CitaEntity c where c.id = :id")
    Optional<CitaEntity> findByIdParaActualizar(@Param("id") Long id);
    boolean existsByMedico_IdAndEstado(Long medicoId, EstadoCita estado);
    boolean existsByPaciente_IdAndEstado(Long pacienteId, EstadoCita estado);
    boolean existsByMedico_IdAndPaciente_IdAndEstadoIn(Long medicoId, Long pacienteId, Collection<EstadoCita> estados);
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

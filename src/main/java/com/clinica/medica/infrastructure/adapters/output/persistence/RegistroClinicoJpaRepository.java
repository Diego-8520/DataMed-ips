package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.infrastructure.adapters.output.persistence.entities.RegistroClinicoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroClinicoJpaRepository extends JpaRepository<RegistroClinicoEntity, Long> {
    boolean existsByCita_Id(Long citaId);
    List<RegistroClinicoEntity> findByPaciente_IdOrderByFechaAtencionDesc(Long pacienteId);
}

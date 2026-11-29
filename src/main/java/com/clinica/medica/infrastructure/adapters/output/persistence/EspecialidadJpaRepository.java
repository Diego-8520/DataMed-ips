package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EspecialidadJpaRepository extends JpaRepository<EspecialidadEntity, Long> {
    List<EspecialidadEntity> findAllByActivoTrueOrderByNombreAsc();
    boolean existsByNombreIgnoreCaseAndActivoTrue(String nombre);
    boolean existsByNombreIgnoreCaseAndActivoTrueAndIdNot(String nombre, Long id);
}

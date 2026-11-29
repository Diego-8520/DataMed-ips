package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.MedicoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedicoJpaRepository extends JpaRepository<MedicoEntity, Long> {
    List<MedicoEntity> findAllByActivoTrue();
    List<MedicoEntity> findDistinctByActivoTrueAndEspecialidades_Id(Long especialidadId);
    boolean existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue(TipoDocumento tipo, String numero);
    boolean existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot(TipoDocumento tipo, String numero, Long id);
    boolean existsByTarjetaProfesionalIgnoreCaseAndActivoTrue(String tarjeta);
    boolean existsByTarjetaProfesionalIgnoreCaseAndActivoTrueAndIdNot(String tarjeta, Long id);
    Optional<MedicoEntity> findByUsuario_IdAndActivoTrue(Long usuarioId);
    boolean existsByActivoTrueAndEspecialidades_Id(Long especialidadId);
}

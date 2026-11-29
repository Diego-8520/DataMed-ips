package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.PacienteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PacienteJpaRepository extends JpaRepository<PacienteEntity, Long> {
    List<PacienteEntity> findAllByActivoTrue();
    Optional<PacienteEntity> findByTipoDocumentoAndNumeroDocumentoAndActivoTrue(
            TipoDocumento tipoDocumento, String numeroDocumento);
    boolean existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue(
            TipoDocumento tipoDocumento, String numeroDocumento);
    boolean existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot(
            TipoDocumento tipoDocumento, String numeroDocumento, Long id);
    boolean existsByEmailAndActivoTrue(String email);
    boolean existsByEmailAndActivoTrueAndIdNot(String email, Long id);
    Optional<PacienteEntity> findFirstByEmailAndActivoTrueAndUsuarioIsNull(String email);
    Optional<PacienteEntity> findByUsuario_IdAndActivoTrue(Long usuarioId);
}

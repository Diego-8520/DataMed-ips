package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long> {
    Optional<UsuarioEntity> findByEmailIgnoreCaseAndActivoTrue(String email);
    boolean existsByEmailIgnoreCase(String email);
    Optional<UsuarioEntity> findByEmailIgnoreCase(String email);
}

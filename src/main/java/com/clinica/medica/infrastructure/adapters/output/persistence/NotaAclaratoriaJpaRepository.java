package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.infrastructure.adapters.output.persistence.entities.NotaAclaratoriaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface NotaAclaratoriaJpaRepository extends JpaRepository<NotaAclaratoriaEntity, Long> {
    List<NotaAclaratoriaEntity> findByRegistro_IdOrderByCreadoEnAsc(Long registroId);
    List<NotaAclaratoriaEntity> findByRegistro_IdInOrderByCreadoEnAsc(Collection<Long> registroIds);
}

package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistroClinicoEntityMappingTest {
    @Test
    void unRegistroPorCitaYTextosLargos() throws Exception {
        assertTrue(RegistroClinicoEntity.class.getDeclaredField("cita").getAnnotation(JoinColumn.class).unique());
        for (String campo : new String[]{"motivoConsulta", "examenFisico", "diagnostico", "tratamiento", "observaciones"}) {
            assertEquals("text", RegistroClinicoEntity.class.getDeclaredField(campo)
                    .getAnnotation(Column.class).columnDefinition(), campo);
        }
        assertTrue(RegistroClinicoEntity.class.isAnnotationPresent(org.hibernate.annotations.Immutable.class));
        assertTrue(NotaAclaratoriaEntity.class.isAnnotationPresent(org.hibernate.annotations.Immutable.class));
        assertEquals("text", NotaAclaratoriaEntity.class.getDeclaredField("contenido")
                .getAnnotation(Column.class).columnDefinition());
    }
}

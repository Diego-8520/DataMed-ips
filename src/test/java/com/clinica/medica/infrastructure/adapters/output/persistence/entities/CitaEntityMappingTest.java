package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CitaEntityMappingTest {
    /** Las restricciones usan columnas que son NULL en citas canceladas, para no chocar con ellas. */
    @Test
    void restriccionesUnicasSobreBloquesOcupados() {
        UniqueConstraint[] restricciones = CitaEntity.class.getAnnotation(Table.class).uniqueConstraints();
        Set<List<String>> columnas = Arrays.stream(restricciones)
                .map(u -> List.of(u.columnNames()))
                .collect(Collectors.toSet());
        assertEquals(Set.of(List.of("medico_id", "bloque_medico"), List.of("paciente_id", "bloque_paciente")),
                columnas);
    }
}

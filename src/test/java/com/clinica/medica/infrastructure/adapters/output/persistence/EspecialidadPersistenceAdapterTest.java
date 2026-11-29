package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EspecialidadPersistenceAdapterTest {
    @Mock
    private EspecialidadJpaRepository repository;

    @InjectMocks
    private EspecialidadPersistenceAdapter adapter;

    @Test
    void guardarMapeaEnAmbasDirecciones() {
        when(repository.save(any(EspecialidadEntity.class)))
                .thenReturn(new EspecialidadEntity(1L, "Pediatría", true));

        assertEquals(new Especialidad(1L, "Pediatría", true),
                adapter.guardar(new Especialidad(null, "Pediatría", true)));
    }

    @Test
    void consultasMapeanEntidades() {
        EspecialidadEntity e = new EspecialidadEntity(1L, "Pediatría", true);
        when(repository.findAllByActivoTrueOrderByNombreAsc()).thenReturn(List.of(e));
        when(repository.findById(1L)).thenReturn(Optional.of(e));
        when(repository.findAllById(Set.of(1L))).thenReturn(List.of(e));

        assertEquals(List.of(new Especialidad(1L, "Pediatría", true)), adapter.listarActivas());
        assertEquals(Optional.of(new Especialidad(1L, "Pediatría", true)), adapter.buscarPorId(1L));
        assertEquals(List.of(new Especialidad(1L, "Pediatría", true)), adapter.buscarPorIds(Set.of(1L)));
    }

    @Test
    void existeActivaPorNombreUsaIdNotCuandoHayExcluir() {
        when(repository.existsByNombreIgnoreCaseAndActivoTrueAndIdNot("Pediatría", 5L)).thenReturn(true);
        when(repository.existsByNombreIgnoreCaseAndActivoTrue("Pediatría")).thenReturn(true);

        assertTrue(adapter.existeActivaPorNombre("Pediatría", 5L));
        assertTrue(adapter.existeActivaPorNombre("Pediatría", null));
    }
}

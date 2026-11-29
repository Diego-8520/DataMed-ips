package com.clinica.medica.application.services;

import com.clinica.medica.application.ports.output.EspecialidadRepositoryPort;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Especialidad;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EspecialidadServiceTest {
    @Mock
    private EspecialidadRepositoryPort repository;

    @Mock
    private com.clinica.medica.application.ports.output.MedicoRepositoryPort medicoRepository;

    @InjectMocks
    private EspecialidadService service;

    private Especialidad capturarGuardada() {
        ArgumentCaptor<Especialidad> captor = ArgumentCaptor.forClass(Especialidad.class);
        verify(repository).guardar(captor.capture());
        return captor.getValue();
    }

    @Test
    void crearGuardaActivaSinId() {
        when(repository.guardar(any())).thenReturn(new Especialidad(1L, "Pediatría", true));

        assertEquals(1L, service.crear(new Especialidad(99L, "Pediatría", false)).id());
        Especialidad guardada = capturarGuardada();
        assertNull(guardada.id());
        assertEquals(true, guardada.activo());
    }

    @Test
    void crearConNombreDuplicadoLanza422() {
        when(repository.existeActivaPorNombre("Pediatría", null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(new Especialidad(null, "Pediatría", true)));
        assertEquals("Ya existe una especialidad activa con el nombre Pediatría", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void listarActivasDelega() {
        when(repository.listarActivas()).thenReturn(List.of(new Especialidad(1L, "Pediatría", true)));
        assertEquals(1, service.listarActivas().size());
    }

    @Test
    void obtenerInactivaLanza404() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(new Especialidad(1L, "X", false)));

        RecursoNoEncontradoException ex =
                assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(1L));
        assertEquals("Especialidad no encontrada: 1", ex.getMessage());
    }

    @Test
    void actualizarValidaNombreExcluyendoSuId() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(new Especialidad(1L, "Pediatria", true)));
        when(repository.existeActivaPorNombre("Pediatría", 1L)).thenReturn(false);
        when(repository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("Pediatría", service.actualizar(1L, new Especialidad(null, "Pediatría", true)).nombre());
        assertEquals(1L, capturarGuardada().id());
    }

    @Test
    void actualizarConNombreDeOtraLanza422() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(new Especialidad(1L, "A", true)));
        when(repository.existeActivaPorNombre("B", 1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> service.actualizar(1L, new Especialidad(null, "B", true)));
        verify(repository, never()).guardar(any());
    }

    @Test
    void eliminarDesactiva() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(new Especialidad(1L, "A", true)));

        service.eliminar(1L);

        assertFalse(capturarGuardada().activo());
    }

    @Test
    void eliminarAsignadaAMedicoActivoLanza422() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(new Especialidad(1L, "A", true)));
        when(medicoRepository.existeActivoConEspecialidad(1L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.eliminar(1L));
        assertEquals("No se puede desactivar una especialidad asignada a médicos activos", ex.getMessage());
        verify(repository, never()).guardar(any());
    }
}

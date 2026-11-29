package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EpsEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.PacienteEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacientePersistenceAdapterTest {
    private static final LocalDate NACIMIENTO = LocalDate.of(1990, 5, 10);

    @Mock
    private PacienteJpaRepository repository;

    @Mock
    private EpsJpaRepository epsRepository;

    @Mock
    private UsuarioJpaRepository usuarioRepository;

    @InjectMocks
    private PacientePersistenceAdapter adapter;

    private static Paciente paciente(Long usuarioId) {
        return new Paciente(4L, TipoDocumento.CC, "123", "Ana", "Pérez", NACIMIENTO,
                "300", "Calle 1", "ana@x.com", 3L, usuarioId, EstadoAfiliacion.ACTIVO, true);
    }

    private static PacienteEntity entidad(EpsEntity eps, UsuarioEntity usuario) {
        return new PacienteEntity(4L, TipoDocumento.CC, "123", "Ana", "Pérez", NACIMIENTO,
                "300", "Calle 1", "ana@x.com", eps, usuario, EstadoAfiliacion.ACTIVO, true);
    }

    @Test
    void guardarResuelveReferenciasYMapeaIds() {
        EpsEntity eps = new EpsEntity(3L, "900", "EPS Salud", true);
        UsuarioEntity usuario = new UsuarioEntity(9L, "ana@x.com", "hash", Role.PACIENTE, true);
        when(epsRepository.getReferenceById(3L)).thenReturn(eps);
        when(usuarioRepository.getReferenceById(9L)).thenReturn(usuario);
        when(repository.save(any(PacienteEntity.class))).thenReturn(entidad(eps, usuario));

        Paciente guardado = adapter.guardar(paciente(9L));

        assertEquals(paciente(9L), guardado);
        assertEquals(3L, guardado.epsId());
        assertEquals(9L, guardado.usuarioId());
    }

    @Test
    void guardarSinUsuarioNoConsultaUsuarios() {
        EpsEntity eps = new EpsEntity(3L, "900", "EPS Salud", true);
        when(epsRepository.getReferenceById(3L)).thenReturn(eps);
        when(repository.save(any(PacienteEntity.class))).thenReturn(entidad(eps, null));

        Paciente guardado = adapter.guardar(paciente(null));

        assertNull(guardado.usuarioId());
        verify(usuarioRepository, never()).getReferenceById(any());
    }

    @Test
    void existeActivoPorDocumentoUsaIdNotCuandoHayExcluir() {
        when(repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot(
                TipoDocumento.CC, "123", 5L)).thenReturn(true);
        when(repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue(
                TipoDocumento.CC, "123")).thenReturn(false);

        assertTrue(adapter.existeActivoPorDocumento(TipoDocumento.CC, "123", 5L));
        assertEquals(false, adapter.existeActivoPorDocumento(TipoDocumento.CC, "123", null));
    }

    @Test
    void existeActivoPorEmailUsaIdNotCuandoHayExcluir() {
        when(repository.existsByEmailAndActivoTrueAndIdNot("ana@x.com", 5L)).thenReturn(true);
        when(repository.existsByEmailAndActivoTrue("ana@x.com")).thenReturn(false);

        assertTrue(adapter.existeActivoPorEmail("ana@x.com", 5L));
        assertEquals(false, adapter.existeActivoPorEmail("ana@x.com", null));
    }

    @Test
    void consultasMapeanEntidadesADominio() {
        EpsEntity eps = new EpsEntity(3L, "900", "EPS Salud", true);
        UsuarioEntity usuario = new UsuarioEntity(9L, "ana@x.com", "hash", Role.PACIENTE, true);
        when(repository.findAllByActivoTrue()).thenReturn(List.of(entidad(eps, null)));
        when(repository.findByUsuario_IdAndActivoTrue(9L))
                .thenReturn(Optional.of(entidad(eps, usuario)));
        when(repository.findFirstByEmailAndActivoTrueAndUsuarioIsNull("ana@x.com"))
                .thenReturn(Optional.of(entidad(eps, null)));
        when(repository.findByTipoDocumentoAndNumeroDocumentoAndActivoTrue(TipoDocumento.CC, "123"))
                .thenReturn(Optional.of(entidad(eps, null)));
        when(repository.findById(4L)).thenReturn(Optional.of(entidad(eps, null)));

        assertEquals(List.of(paciente(null)), adapter.listarActivos());
        assertEquals(Optional.of(paciente(9L)), adapter.buscarActivoPorUsuarioId(9L));
        assertEquals(Optional.of(paciente(null)), adapter.buscarActivoPorEmailSinUsuario("ana@x.com"));
        assertEquals(Optional.of(paciente(null)),
                adapter.buscarActivoPorDocumento(TipoDocumento.CC, "123"));
        assertEquals(Optional.of(paciente(null)), adapter.buscarPorId(4L));
    }
}

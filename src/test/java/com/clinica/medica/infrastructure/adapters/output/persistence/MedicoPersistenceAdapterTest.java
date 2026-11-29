package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.MedicoEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicoPersistenceAdapterTest {
    @Mock
    private MedicoJpaRepository repository;
    @Mock
    private UsuarioJpaRepository usuarioRepository;
    @Mock
    private EspecialidadJpaRepository especialidadRepository;

    @InjectMocks
    private MedicoPersistenceAdapter adapter;

    private static final UsuarioEntity USUARIO = new UsuarioEntity(9L, "l@x.com", "h", Role.MEDICO, true);
    private static final EspecialidadEntity PEDIATRIA = new EspecialidadEntity(1L, "Pediatría", true);

    private static Medico medico() {
        return new Medico(4L, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", "300", 9L, Set.of(1L), true);
    }

    private static MedicoEntity entidad() {
        return new MedicoEntity(4L, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", "300",
                USUARIO, Set.of(PEDIATRIA), true);
    }

    @Test
    void guardarResuelveReferenciasYMapeaIds() {
        when(usuarioRepository.getReferenceById(9L)).thenReturn(USUARIO);
        when(especialidadRepository.findAllById(Set.of(1L))).thenReturn(List.of(PEDIATRIA));
        when(repository.save(any(MedicoEntity.class))).thenReturn(entidad());

        assertEquals(medico(), adapter.guardar(medico()));

        ArgumentCaptor<MedicoEntity> captor = ArgumentCaptor.forClass(MedicoEntity.class);
        verify(repository).save(captor.capture());
        assertEquals(Set.of(PEDIATRIA), captor.getValue().getEspecialidades());
        assertEquals(USUARIO, captor.getValue().getUsuario());
    }

    @Test
    void consultasMapeanEntidades() {
        when(repository.findAllByActivoTrue()).thenReturn(List.of(entidad()));
        when(repository.findDistinctByActivoTrueAndEspecialidades_Id(1L)).thenReturn(List.of(entidad()));
        when(repository.findById(4L)).thenReturn(Optional.of(entidad()));
        when(repository.findByUsuario_IdAndActivoTrue(9L)).thenReturn(Optional.of(entidad()));

        assertEquals(List.of(medico()), adapter.listarActivos());
        assertEquals(List.of(medico()), adapter.listarActivosPorEspecialidad(1L));
        assertEquals(Optional.of(medico()), adapter.buscarPorId(4L));
        assertEquals(Optional.of(medico()), adapter.buscarActivoPorUsuarioId(9L));
    }

    @Test
    void existenciasUsanIdNotCuandoHayExcluir() {
        when(repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot(TipoDocumento.CC, "123", 4L))
                .thenReturn(true);
        when(repository.existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue(TipoDocumento.CC, "123"))
                .thenReturn(false);
        when(repository.existsByTarjetaProfesionalIgnoreCaseAndActivoTrueAndIdNot("TP-01", 4L)).thenReturn(true);
        when(repository.existsByTarjetaProfesionalIgnoreCaseAndActivoTrue("TP-01")).thenReturn(false);
        when(repository.existsByActivoTrueAndEspecialidades_Id(1L)).thenReturn(true);

        assertTrue(adapter.existeActivoPorDocumento(TipoDocumento.CC, "123", 4L));
        assertFalse(adapter.existeActivoPorDocumento(TipoDocumento.CC, "123", null));
        assertTrue(adapter.existeActivoPorTarjeta("TP-01", 4L));
        assertFalse(adapter.existeActivoPorTarjeta("TP-01", null));
        assertTrue(adapter.existeActivoConEspecialidad(1L));
    }
}

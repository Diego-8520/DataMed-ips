package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.Usuario;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioPersistenceAdapterTest {
    @Mock
    private UsuarioJpaRepository repository;

    @InjectMocks
    private UsuarioPersistenceAdapter adapter;

    @Test
    void existePorEmailDelegaAlRepositorio() {
        when(repository.existsByEmailIgnoreCase("persona@datamed.test")).thenReturn(true);

        assertEquals(true, adapter.existePorEmail("persona@datamed.test"));
    }

    @Test
    void buscarPorEmailIgnoraMayusculas() {
        when(repository.findByEmailIgnoreCase("ana@x.com"))
                .thenReturn(java.util.Optional.of(new UsuarioEntity(
                        9L, "Ana@X.com", "hash", Role.PACIENTE, true)));

        assertEquals(java.util.Optional.of(new Usuario(
                9L, "Ana@X.com", "hash", Role.PACIENTE, true)),
                adapter.buscarPorEmail("ana@x.com"));
    }

    @Test
    void guardarYBuscarConservanNumeroDocumento() {
        Usuario usuario = new Usuario(null, "ana@x.com", "hash", Role.PACIENTE, true, "123");
        when(repository.save(org.mockito.ArgumentMatchers.argThat(
                (UsuarioEntity e) -> "123".equals(e.getNumeroDocumento()))))
                .thenReturn(new UsuarioEntity(9L, "ana@x.com", "hash", Role.PACIENTE, true, "123"));
        when(repository.findByEmailIgnoreCase("ana@x.com"))
                .thenReturn(java.util.Optional.of(
                        new UsuarioEntity(9L, "ana@x.com", "hash", Role.PACIENTE, true, "123")));

        assertEquals("123", adapter.guardar(usuario).numeroDocumento());
        assertEquals("123", adapter.buscarPorEmail("ana@x.com").orElseThrow().numeroDocumento());
    }

    @Test
    void buscarPorIdMapea() {
        when(repository.findById(9L)).thenReturn(java.util.Optional.of(
                new UsuarioEntity(9L, "a@x.com", "h", Role.MEDICO, true, "1")));

        assertEquals(java.util.Optional.of(new Usuario(9L, "a@x.com", "h", Role.MEDICO, true, "1")),
                adapter.buscarPorId(9L));
    }

    @Test
    void guardarMapeaUsuarioEnAmbasDirecciones() {
        Usuario usuario = new Usuario(
                null, "persona@datamed.test", "hash", Role.PACIENTE, true);
        when(repository.save(any(UsuarioEntity.class)))
                .thenReturn(new UsuarioEntity(
                        9L, "persona@datamed.test", "hash", Role.PACIENTE, true));

        assertEquals(new Usuario(
                9L, "persona@datamed.test", "hash", Role.PACIENTE, true),
                adapter.guardar(usuario));
    }
}

package com.clinica.medica.application.services;

import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.output.EventoRegistroPuerto;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.TipoDocumento;
import java.time.LocalDate;
import java.util.Optional;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {
    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    @Mock
    private EventoRegistroPuerto eventoRegistroPuerto;

    @Mock
    private PacienteRepositoryPort pacienteRepository;

    @InjectMocks
    private UsuarioService service;

    @Test
    void registrarGuardaUsuarioPacienteYPublicaEventoSinContrasena() {
        Usuario guardado = new Usuario(7L, "persona@datamed.test", "hash", Role.PACIENTE, true);
        when(usuarioRepository.existePorEmail(guardado.email())).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class))).thenReturn(guardado);

        assertEquals(guardado, service.registrar(guardado.email(), guardado.password(), null));

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).guardar(usuarioCaptor.capture());
        assertEquals(Role.PACIENTE, usuarioCaptor.getValue().rol());
        assertEquals("hash", usuarioCaptor.getValue().password());

        ArgumentCaptor<RegistroCreadoEvento> eventoCaptor =
                ArgumentCaptor.forClass(RegistroCreadoEvento.class);
        verify(eventoRegistroPuerto).publicar(eventoCaptor.capture());
        assertEquals(RegistroCreadoEvento.TipoRegistro.USUARIO, eventoCaptor.getValue().tipo());
        assertEquals(guardado.id(), eventoCaptor.getValue().id());
        assertEquals(guardado.email(), eventoCaptor.getValue().identificador());
        assertNull(eventoCaptor.getValue().nombre());
    }

    @Test
    void registrarCorreoExistenteLanzaExcepcionSinGuardarNiPublicar() {
        when(usuarioRepository.existePorEmail("persona@datamed.test")).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> service.registrar("persona@datamed.test", "hash", null));

        verify(usuarioRepository, never()).guardar(any());
        verify(eventoRegistroPuerto, never()).publicar(any());
    }

    private static Paciente pacienteSinUsuario() {
        return new Paciente(5L, TipoDocumento.CC, "123", "Ana", "Pérez", LocalDate.of(1990, 5, 10),
                null, null, "ana@x.com", 3L, null, EstadoAfiliacion.ACTIVO, true);
    }

    @Test
    void registrarVinculaPacienteExistente() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true));
        when(pacienteRepository.buscarActivoPorEmailSinUsuario("ana@x.com"))
                .thenReturn(Optional.of(pacienteSinUsuario()));

        service.registrar("ana@x.com", "hash", "123");

        ArgumentCaptor<Paciente> captor = ArgumentCaptor.forClass(Paciente.class);
        verify(pacienteRepository).guardar(captor.capture());
        assertEquals(7L, captor.getValue().usuarioId());
        assertEquals(5L, captor.getValue().id());
    }

    @Test
    void registrarConMayusculasVinculaPaciente() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true));
        when(pacienteRepository.buscarActivoPorEmailSinUsuario("ana@x.com"))
                .thenReturn(Optional.of(pacienteSinUsuario()));

        service.registrar("Ana@X.com", "hash", "123");

        verify(pacienteRepository).guardar(any(Paciente.class));
    }

    @Test
    void registrarSinPacienteNoGuardaPacientes() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true));
        when(pacienteRepository.buscarActivoPorEmailSinUsuario("ana@x.com")).thenReturn(Optional.empty());

        service.registrar("ana@x.com", "hash", null);

        verify(pacienteRepository, never()).guardar(any());
    }

    @Test
    void registrarGuardaCorreoNormalizado() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true));

        service.registrar("  Ana@X.com ", "hash", null);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).guardar(captor.capture());
        assertEquals("ana@x.com", captor.getValue().email());
    }

    @Test
    void registrarConDocumentoDistintoNoVinculaPaciente() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true, "999"));
        when(pacienteRepository.buscarActivoPorEmailSinUsuario("ana@x.com"))
                .thenReturn(Optional.of(pacienteSinUsuario()));

        service.registrar("ana@x.com", "hash", "999");

        verify(pacienteRepository, never()).guardar(any());
    }

    @Test
    void registrarSinDocumentoNoVinculaPaciente() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true));
        org.mockito.Mockito.lenient().when(pacienteRepository.buscarActivoPorEmailSinUsuario("ana@x.com"))
                .thenReturn(Optional.of(pacienteSinUsuario()));

        service.registrar("ana@x.com", "hash", null);

        verify(pacienteRepository, never()).guardar(any());
    }

    @Test
    void registrarGuardaDocumentoRecortado() {
        when(usuarioRepository.existePorEmail("ana@x.com")).thenReturn(false);
        when(usuarioRepository.guardar(any(Usuario.class)))
                .thenReturn(new Usuario(7L, "ana@x.com", "hash", Role.PACIENTE, true, "123"));

        service.registrar("ana@x.com", "hash", " 123 ");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).guardar(captor.capture());
        assertEquals("123", captor.getValue().numeroDocumento());
    }
}

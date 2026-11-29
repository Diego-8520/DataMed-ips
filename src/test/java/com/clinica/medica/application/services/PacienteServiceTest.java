package com.clinica.medica.application.services;

import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.output.EpsRepositoryPort;
import com.clinica.medica.application.ports.output.EventoRegistroPuerto;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Eps;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.domain.model.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacienteServiceTest {
    @Mock
    private PacienteRepositoryPort repository;
    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private EpsRepositoryPort epsRepository;
    @Mock
    private EventoRegistroPuerto eventoRegistroPuerto;
    @Mock
    private com.clinica.medica.application.ports.output.CitaRepositoryPort citaRepository;

    @InjectMocks
    private PacienteService service;

    private static Paciente paciente(Long id, TipoDocumento tipo, String numero, String email,
            Long usuarioId, EstadoAfiliacion estado) {
        return new Paciente(id, tipo, numero, "Ana", "Pérez", LocalDate.of(1990, 5, 10),
                "300", "Calle 1", email, 3L, usuarioId, estado, true);
    }

    private static Paciente nuevo() {
        return paciente(null, TipoDocumento.CC, "123", "ana@x.com", null, null);
    }

    private void epsActiva() {
        when(epsRepository.buscarPorId(3L)).thenReturn(Optional.of(new Eps(3L, "900", "EPS", true)));
    }

    private Paciente capturarGuardado() {
        ArgumentCaptor<Paciente> captor = ArgumentCaptor.forClass(Paciente.class);
        verify(repository).guardar(captor.capture());
        return captor.getValue();
    }

    private void guardarDevuelveArgumento(Long id) {
        when(repository.guardar(any(Paciente.class))).thenAnswer(inv -> {
            Paciente p = inv.getArgument(0);
            return new Paciente(id, p.tipoDocumento(), p.numeroDocumento(), p.nombres(),
                    p.apellidos(), p.fechaNacimiento(), p.telefono(), p.direccion(), p.email(),
                    p.epsId(), p.usuarioId(), p.estadoAfiliacion(), p.activo());
        });
    }

    // ---------- crear ----------

    @Test
    void crearSinUsuarioExistenteGuardaYPublicaEvento() {
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com")).thenReturn(Optional.empty());
        guardarDevuelveArgumento(10L);

        Paciente creado = service.crear(nuevo());

        assertEquals(10L, creado.id());
        assertNull(creado.usuarioId());
        assertEquals(EstadoAfiliacion.ACTIVO, creado.estadoAfiliacion());
        ArgumentCaptor<RegistroCreadoEvento> evento = ArgumentCaptor.forClass(RegistroCreadoEvento.class);
        verify(eventoRegistroPuerto).publicar(evento.capture());
        assertEquals(RegistroCreadoEvento.TipoRegistro.PACIENTE, evento.getValue().tipo());
        assertEquals(10L, evento.getValue().id());
        assertEquals("CC-123", evento.getValue().identificador());
        assertEquals("Ana Pérez", evento.getValue().nombre());
    }

    @Test
    void crearConCorreoDeUsuarioExistenteLoVincula() {
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true, "123")));
        guardarDevuelveArgumento(10L);

        service.crear(nuevo());

        assertEquals(9L, capturarGuardado().usuarioId());
    }

    @Test
    void crearConCorreoDeUsuarioYaVinculadoNoLoVinculaDeNuevo() {
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true, "123")));
        when(repository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(
                paciente(7L, TipoDocumento.CC, "777", "otro@x.com", 9L, EstadoAfiliacion.ACTIVO)));
        guardarDevuelveArgumento(10L);

        service.crear(nuevo());

        assertNull(capturarGuardado().usuarioId());
    }

    @Test
    void crearConCorreoDeUsuarioConOtroDocumentoNoLoVincula() {
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true, "999")));
        guardarDevuelveArgumento(10L);

        service.crear(nuevo());

        assertNull(capturarGuardado().usuarioId());
    }

    @Test
    void crearConCorreoDeUsuarioSinDocumentoNoLoVincula() {
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true)));
        guardarDevuelveArgumento(10L);

        service.crear(nuevo());

        assertNull(capturarGuardado().usuarioId());
    }

    @Test
    void crearConCorreoYDocumentoDeCuentaMedicoNoLaVincula() {
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.MEDICO, true, "123")));
        guardarDevuelveArgumento(10L);

        service.crear(nuevo());

        assertNull(capturarGuardado().usuarioId());
    }

    @Test
    void crearSinCorreoNoBuscaUsuario() {
        epsActiva();
        guardarDevuelveArgumento(10L);

        service.crear(paciente(null, TipoDocumento.CC, "123", null, null, null));

        verify(usuarioRepository, never()).buscarPorEmail(anyString());
    }

    @Test
    void crearConEpsInactivaLanza422() {
        when(epsRepository.buscarPorId(3L)).thenReturn(Optional.of(new Eps(3L, "900", "EPS", false)));

        assertThrows(ReglaNegocioException.class, () -> service.crear(nuevo()));
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConEpsInexistenteLanza422() {
        when(epsRepository.buscarPorId(3L)).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> service.crear(nuevo()));
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConDocumentoDuplicadoLanza422() {
        epsActiva();
        when(repository.existeActivoPorDocumento(TipoDocumento.CC, "123", null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(nuevo()));
        assertEquals("Ya existe un paciente activo con el documento CC 123", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConCorreoDuplicadoLanza422() {
        epsActiva();
        when(repository.existeActivoPorEmail("ana@x.com", null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(nuevo()));
        assertEquals("Ya existe un paciente activo con el correo ana@x.com", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearPermiteDocumentoDePacienteDesactivado() {
        epsActiva();
        when(repository.existeActivoPorDocumento(TipoDocumento.CC, "123", null)).thenReturn(false);
        guardarDevuelveArgumento(11L);

        assertEquals(11L, service.crear(nuevo()).id());
    }

    // ---------- actualizar ----------

    private void actualExistente(Paciente actual) {
        when(repository.buscarPorId(5L)).thenReturn(Optional.of(actual));
    }

    @Test
    void actualizarAEpsInactivaLanza422() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", "ana@x.com", null, EstadoAfiliacion.ACTIVO));
        when(epsRepository.buscarPorId(3L)).thenReturn(Optional.of(new Eps(3L, "900", "EPS", false)));

        assertThrows(ReglaNegocioException.class, () -> service.actualizar(5L, nuevo()));
        verify(repository, never()).guardar(any());
    }

    @Test
    void actualizarCambiandoNumeroDocumentoLanza422() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", "ana@x.com", null, EstadoAfiliacion.ACTIVO));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.actualizar(5L,
                paciente(null, TipoDocumento.CC, "999", "ana@x.com", null, null)));
        assertEquals("El número de documento de un paciente no se puede modificar", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void actualizarCambiandoTipoDocumentoConservaNumero() {
        actualExistente(paciente(5L, TipoDocumento.RC, "123", null, null, EstadoAfiliacion.ACTIVO));
        epsActiva();
        guardarDevuelveArgumento(5L);

        service.actualizar(5L, paciente(null, TipoDocumento.TI, "123", null, null, null));

        Paciente guardado = capturarGuardado();
        assertEquals(TipoDocumento.TI, guardado.tipoDocumento());
        assertEquals("123", guardado.numeroDocumento());
        verify(repository).existeActivoPorDocumento(TipoDocumento.TI, "123", 5L);
    }

    @Test
    void actualizarCambiandoCorreoConUsuarioVinculadoMantieneVinculo() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", "ana@x.com", 9L, EstadoAfiliacion.ACTIVO));
        epsActiva();
        guardarDevuelveArgumento(5L);

        service.actualizar(5L, paciente(null, TipoDocumento.CC, "123", "nuevo@x.com", null, null));

        Paciente guardado = capturarGuardado();
        assertEquals("nuevo@x.com", guardado.email());
        assertEquals(9L, guardado.usuarioId());
        verify(usuarioRepository, never()).guardar(any());
        verify(usuarioRepository, never()).buscarPorEmail(anyString());
    }

    @Test
    void actualizarConCorreoDeOtroPacienteActivoLanza422() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", "ana@x.com", null, EstadoAfiliacion.ACTIVO));
        epsActiva();
        when(repository.existeActivoPorEmail("otro@x.com", 5L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> service.actualizar(5L,
                paciente(null, TipoDocumento.CC, "123", "otro@x.com", null, null)));
        verify(repository, never()).guardar(any());
    }

    @Test
    void actualizarSinUsuarioConCorreoDeUsuarioLoVincula() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", null, null, EstadoAfiliacion.ACTIVO));
        epsActiva();
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true, "123")));
        guardarDevuelveArgumento(5L);

        service.actualizar(5L, nuevo());

        assertEquals(9L, capturarGuardado().usuarioId());
    }

    @Test
    void actualizarConservaEstadoAfiliacion() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", "ana@x.com", null, EstadoAfiliacion.MORA));
        epsActiva();
        lenient().when(usuarioRepository.buscarPorEmail(anyString())).thenReturn(Optional.empty());
        guardarDevuelveArgumento(5L);

        service.actualizar(5L, paciente(null, TipoDocumento.CC, "123", "ana@x.com", null,
                EstadoAfiliacion.ACTIVO));

        assertEquals(EstadoAfiliacion.MORA, capturarGuardado().estadoAfiliacion());
    }

    @Test
    void actualizarPacienteInexistenteLanza404() {
        when(repository.buscarPorId(5L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.actualizar(5L, nuevo()));
    }

    // ---------- estado, eliminar, consultas ----------

    @Test
    void cambiarEstadoAfiliacionGuardaNuevoEstado() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", null, null, EstadoAfiliacion.ACTIVO));
        guardarDevuelveArgumento(5L);

        Paciente resultado = service.cambiarEstadoAfiliacion(5L, EstadoAfiliacion.MORA);

        assertEquals(EstadoAfiliacion.MORA, resultado.estadoAfiliacion());
        assertEquals(EstadoAfiliacion.MORA, capturarGuardado().estadoAfiliacion());
    }

    @Test
    void eliminarDesactiva() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", null, null, EstadoAfiliacion.ACTIVO));

        service.eliminar(5L);

        assertFalse(capturarGuardado().activo());
    }

    @Test
    void eliminarConCitasProgramadasLanza422() {
        actualExistente(paciente(5L, TipoDocumento.CC, "123", null, null, EstadoAfiliacion.ACTIVO));
        when(citaRepository.existenProgramadasDePaciente(5L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.eliminar(5L));
        assertEquals("El paciente tiene citas programadas; cancélelas antes de desactivarlo", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void obtenerPacienteInactivoLanza404() {
        when(repository.buscarPorId(5L)).thenReturn(Optional.of(
                paciente(5L, TipoDocumento.CC, "123", null, null, EstadoAfiliacion.ACTIVO).desactivado()));

        RecursoNoEncontradoException ex =
                assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(5L));
        assertEquals("Paciente no encontrado: 5", ex.getMessage());
    }

    @Test
    void buscarPorDocumentoInexistenteLanza404() {
        when(repository.buscarActivoPorDocumento(TipoDocumento.CC, "123")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> service.buscarPorDocumento(TipoDocumento.CC, "123"));
    }

    @Test
    void obtenerPorEmailUsuarioDevuelveFichaVinculada() {
        Paciente vinculado = paciente(5L, TipoDocumento.CC, "123", "otro@x.com", 9L, EstadoAfiliacion.ACTIVO);
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true)));
        when(repository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(vinculado));

        assertEquals(vinculado, service.obtenerPorEmailUsuario("ana@x.com"));
    }

    @Test
    void obtenerPorEmailUsuarioSinFichaLanza404() {
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "ana@x.com", "h", Role.PACIENTE, true)));
        when(repository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> service.obtenerPorEmailUsuario("ana@x.com"));
        assertEquals("El usuario no tiene ficha de paciente", ex.getMessage());
    }

    @Test
    void obtenerPorEmailUsuarioInexistenteLanza404() {
        when(usuarioRepository.buscarPorEmail("nadie@x.com")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> service.obtenerPorEmailUsuario("nadie@x.com"));
    }
}

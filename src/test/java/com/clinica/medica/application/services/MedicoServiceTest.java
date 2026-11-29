package com.clinica.medica.application.services;

import com.clinica.medica.application.model.MedicoDetalle;
import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.output.EspecialidadRepositoryPort;
import com.clinica.medica.application.ports.output.EventoRegistroPuerto;
import com.clinica.medica.application.ports.output.MedicoRepositoryPort;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Medico;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicoServiceTest {
    @Mock
    private MedicoRepositoryPort repository;
    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private PacienteRepositoryPort pacienteRepository;
    @Mock
    private EspecialidadRepositoryPort especialidadRepository;
    @Mock
    private EventoRegistroPuerto eventoRegistroPuerto;
    @Mock
    private com.clinica.medica.application.ports.output.CitaRepositoryPort citaRepository;

    @InjectMocks
    private MedicoService service;

    private static final Especialidad PEDIATRIA = new Especialidad(1L, "Pediatría", true);
    private static final Usuario CUENTA = new Usuario(9L, "luis@x.com", "h", Role.PACIENTE, true);

    private static Medico medico(Long id, String numero, String tarjeta, Set<Long> especialidades) {
        return new Medico(id, TipoDocumento.CC, numero, "Luis", "Gómez", tarjeta, "300", 9L, especialidades, true);
    }

    private static Medico nuevo() {
        return new Medico(null, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", "300", null, Set.of(1L), null);
    }

    private void cuentaValida() {
        when(usuarioRepository.buscarPorEmail("luis@x.com")).thenReturn(Optional.of(CUENTA));
    }

    private void especialidadesValidas() {
        lenient().when(especialidadRepository.buscarPorIds(anyCollection())).thenReturn(List.of(PEDIATRIA));
    }

    private void guardarDevuelveArgumento(Long id) {
        when(repository.guardar(any(Medico.class))).thenAnswer(inv -> {
            Medico m = inv.getArgument(0);
            return new Medico(id, m.tipoDocumento(), m.numeroDocumento(), m.nombres(), m.apellidos(),
                    m.tarjetaProfesional(), m.telefono(), m.usuarioId(), m.especialidadIds(), m.activo());
        });
    }

    private Medico capturarGuardado() {
        ArgumentCaptor<Medico> captor = ArgumentCaptor.forClass(Medico.class);
        verify(repository).guardar(captor.capture());
        return captor.getValue();
    }

    // ---------- crear ----------

    @Test
    void crearGuardaMedicoAsignaRolYPublicaEvento() {
        cuentaValida();
        especialidadesValidas();
        guardarDevuelveArgumento(4L);

        MedicoDetalle detalle = service.crear(nuevo(), "  Luis@X.com ");

        assertEquals(4L, detalle.medico().id());
        assertEquals(List.of(PEDIATRIA), detalle.especialidades());
        assertEquals(9L, capturarGuardado().usuarioId());
        verify(usuarioRepository).guardar(CUENTA.conRol(Role.MEDICO));
        ArgumentCaptor<RegistroCreadoEvento> evento = ArgumentCaptor.forClass(RegistroCreadoEvento.class);
        verify(eventoRegistroPuerto).publicar(evento.capture());
        assertEquals(RegistroCreadoEvento.TipoRegistro.MEDICO, evento.getValue().tipo());
        assertEquals("TP-01", evento.getValue().identificador());
        assertEquals("Luis Gómez", evento.getValue().nombre());
    }

    @Test
    void crearConCuentaInexistenteLanza422() {
        when(usuarioRepository.buscarPorEmail("nadie@x.com")).thenReturn(Optional.empty());

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(nuevo(), "nadie@x.com"));
        assertEquals("No existe una cuenta activa con el correo nadie@x.com", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConCuentaInactivaLanza422() {
        when(usuarioRepository.buscarPorEmail("luis@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "luis@x.com", "h", Role.PACIENTE, false)));

        assertThrows(ReglaNegocioException.class, () -> service.crear(nuevo(), "luis@x.com"));
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConCuentaAdminLanza422SinDegradarla() {
        when(usuarioRepository.buscarPorEmail("luis@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "luis@x.com", "h", Role.ADMIN, true)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(nuevo(), "luis@x.com"));
        assertEquals("Solo se puede asignar el rol MEDICO a cuentas con rol PACIENTE", ex.getMessage());
        verify(usuarioRepository, never()).guardar(any());
    }

    @Test
    void crearConCuentaQueYaEsMedicoLanza422() {
        cuentaValida();
        when(repository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(medico(2L, "777", "TP-77", Set.of(1L))));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(nuevo(), "luis@x.com"));
        assertEquals("La cuenta ya tiene un perfil de médico activo", ex.getMessage());
    }

    @Test
    void crearConCuentaConFichaDePacienteLanza422() {
        cuentaValida();
        when(pacienteRepository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(new Paciente(5L,
                TipoDocumento.CC, "123", "Luis", "Gómez", LocalDate.of(1980, 1, 1), null, null,
                "luis@x.com", 3L, 9L, EstadoAfiliacion.ACTIVO, true)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(nuevo(), "luis@x.com"));
        assertEquals("La cuenta tiene una ficha de paciente activa; el médico necesita una cuenta propia",
                ex.getMessage());
        verify(usuarioRepository, never()).guardar(any());
    }

    @Test
    void crearConDocumentoDuplicadoLanza422() {
        cuentaValida();
        when(repository.existeActivoPorDocumento(TipoDocumento.CC, "123", null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(nuevo(), "luis@x.com"));
        assertEquals("Ya existe un médico activo con el documento CC 123", ex.getMessage());
    }

    @Test
    void crearConTarjetaDuplicadaLanza422() {
        cuentaValida();
        when(repository.existeActivoPorTarjeta("TP-01", null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.crear(nuevo(), "luis@x.com"));
        assertEquals("Ya existe un médico activo con la tarjeta profesional TP-01", ex.getMessage());
    }

    @Test
    void crearSinEspecialidadesLanza422() {
        cuentaValida();

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(
                new Medico(null, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", null, null, Set.of(), null),
                "luis@x.com"));
        assertEquals("Debe indicar al menos una especialidad", ex.getMessage());
    }

    @Test
    void crearConEspecialidadInactivaOInexistenteLanza422() {
        cuentaValida();
        when(especialidadRepository.buscarPorIds(anyCollection()))
                .thenReturn(List.of(new Especialidad(1L, "Pediatría", false)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(
                new Medico(null, TipoDocumento.CC, "123", "Luis", "Gómez", "TP-01", null, null, Set.of(1L, 2L), null),
                "luis@x.com"));
        assertEquals("Especialidad no encontrada o inactiva: [1, 2]", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    // ---------- actualizar ----------

    @Test
    void actualizarCambiandoNumeroDocumentoLanza422() {
        when(repository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, "123", "TP-01", Set.of(1L))));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.actualizar(4L, medico(null, "999", "TP-01", Set.of(1L))));
        assertEquals("El número de documento de un médico no se puede modificar", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void actualizarConservaCuentaYValidaExcluyendoSuId() {
        when(repository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, "123", "TP-01", Set.of(1L))));
        especialidadesValidas();
        guardarDevuelveArgumento(4L);

        Medico cambios = new Medico(null, TipoDocumento.CE, "123", "Luis", "Gómez", "TP-02", "311", 99L,
                Set.of(1L), true);
        service.actualizar(4L, cambios);

        Medico guardado = capturarGuardado();
        assertEquals(9L, guardado.usuarioId());
        assertEquals(TipoDocumento.CE, guardado.tipoDocumento());
        assertEquals("TP-02", guardado.tarjetaProfesional());
        verify(repository).existeActivoPorDocumento(TipoDocumento.CE, "123", 4L);
        verify(repository).existeActivoPorTarjeta("TP-02", 4L);
        verify(usuarioRepository, never()).guardar(any());
    }

    @Test
    void actualizarMedicoInactivoLanza404() {
        when(repository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, "123", "TP-01", Set.of(1L)).desactivado()));

        assertThrows(RecursoNoEncontradoException.class,
                () -> service.actualizar(4L, medico(null, "123", "TP-01", Set.of(1L))));
    }

    // ---------- eliminar ----------

    @Test
    void eliminarDesactivaYDevuelveRolPaciente() {
        when(repository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, "123", "TP-01", Set.of(1L))));
        Usuario cuentaMedico = CUENTA.conRol(Role.MEDICO);
        when(usuarioRepository.buscarPorId(9L)).thenReturn(Optional.of(cuentaMedico));

        service.eliminar(4L);

        assertFalse(capturarGuardado().activo());
        verify(usuarioRepository).guardar(cuentaMedico.conRol(Role.PACIENTE));
    }

    @Test
    void eliminarConCitasProgramadasLanza422() {
        when(repository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, "123", "TP-01", Set.of(1L))));
        when(citaRepository.existenProgramadasDeMedico(4L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.eliminar(4L));
        assertEquals("El médico tiene citas programadas; reasígnelas o cancélelas antes de desactivarlo",
                ex.getMessage());
        verify(repository, never()).guardar(any());
        verify(usuarioRepository, never()).guardar(any());
    }

    // ---------- consultas ----------

    @Test
    void listarPorEspecialidadIncluyeNombres() {
        when(repository.listarActivosPorEspecialidad(1L)).thenReturn(List.of(medico(4L, "123", "TP-01", Set.of(1L))));
        especialidadesValidas();

        List<MedicoDetalle> lista = service.listar(1L);

        assertEquals(1, lista.size());
        assertEquals(List.of(PEDIATRIA), lista.get(0).especialidades());
    }

    @Test
    void listarSinFiltroDevuelveActivos() {
        when(repository.listarActivos()).thenReturn(List.of());

        assertEquals(List.of(), service.listar(null));
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(repository.buscarPorId(4L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex =
                assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(4L));
        assertEquals("Médico no encontrado: 4", ex.getMessage());
    }

    @Test
    void obtenerPorEmailUsuarioSinPerfilLanza404() {
        when(usuarioRepository.buscarPorEmail("luis@x.com")).thenReturn(Optional.of(CUENTA));
        when(repository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> service.obtenerPorEmailUsuario("luis@x.com"));
        assertEquals("El usuario no tiene perfil de médico", ex.getMessage());
    }

    @Test
    void obtenerPorEmailUsuarioDevuelvePerfil() {
        when(usuarioRepository.buscarPorEmail("luis@x.com")).thenReturn(Optional.of(CUENTA));
        when(repository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(medico(4L, "123", "TP-01", Set.of(1L))));
        especialidadesValidas();

        assertEquals(4L, service.obtenerPorEmailUsuario("luis@x.com").medico().id());
    }
}

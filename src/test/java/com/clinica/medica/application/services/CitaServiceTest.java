package com.clinica.medica.application.services;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.model.PoliticaCitas;
import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.output.CitaRepositoryPort;
import com.clinica.medica.application.ports.output.EpsRepositoryPort;
import com.clinica.medica.application.ports.output.EventoRegistroPuerto;
import com.clinica.medica.application.ports.output.MedicoRepositoryPort;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.AccesoDenegadoException;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.domain.model.Eps;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.domain.model.HorarioAtencion;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.domain.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    /** Martes 2026-12-01 08:00 en Bogotá. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 8, 0);
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private static final Actor RECEPCION = new Actor("rec@x.com", Role.RECEPCIONISTA);
    private static final Actor ANA = new Actor("ana@x.com", Role.PACIENTE);
    private static final Actor OTRO_PACIENTE = new Actor("otro@x.com", Role.PACIENTE);
    private static final Actor DR_LUIS = new Actor("luis@x.com", Role.MEDICO);

    @Mock
    private CitaRepositoryPort repository;
    @Mock
    private PacienteRepositoryPort pacienteRepository;
    @Mock
    private MedicoRepositoryPort medicoRepository;
    @Mock
    private EpsRepositoryPort epsRepository;
    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private EventoRegistroPuerto eventoRegistroPuerto;

    private CitaService service;

    @BeforeEach
    void setUp() {
        HorarioAtencion horario = new HorarioAtencion(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                LocalTime.of(7, 0), LocalTime.of(17, 0), 30);
        Clock clock = Clock.fixed(AHORA.atZone(BOGOTA).toInstant(), BOGOTA);
        service = new CitaService(repository, pacienteRepository, medicoRepository, epsRepository,
                usuarioRepository, eventoRegistroPuerto, horario, new PoliticaCitas(2), clock);
    }

    private static Paciente paciente(EstadoAfiliacion estado, boolean activo) {
        return new Paciente(5L, TipoDocumento.CC, "1", "Ana", "Pérez", LocalDate.of(1990, 1, 1), null, null,
                "ana@x.com", 3L, 7L, estado, activo);
    }

    private static Medico medico(Long id, boolean activo) {
        return new Medico(id, TipoDocumento.CC, "2", "Luis", "Gómez", "TP", null, 9L, Set.of(2L), activo);
    }

    private static Cita cita(LocalDateTime hora, EstadoCita estado) {
        return new Cita(1L, 5L, 4L, 2L, hora, estado, null);
    }

    private void pacienteValido() {
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.of(paciente(EstadoAfiliacion.ACTIVO, true)));
        lenient().when(epsRepository.buscarPorId(3L)).thenReturn(Optional.of(new Eps(3L, "9", "EPS", true)));
    }

    private void medicoValido() {
        lenient().when(medicoRepository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, true)));
    }

    private void anaEsPaciente5() {
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(7L, "ana@x.com", "h", Role.PACIENTE, true)));
        when(pacienteRepository.buscarActivoPorUsuarioId(7L))
                .thenReturn(Optional.of(paciente(EstadoAfiliacion.ACTIVO, true)));
    }

    private void otroEsPaciente6() {
        when(usuarioRepository.buscarPorEmail("otro@x.com"))
                .thenReturn(Optional.of(new Usuario(8L, "otro@x.com", "h", Role.PACIENTE, true)));
        when(pacienteRepository.buscarActivoPorUsuarioId(8L)).thenReturn(Optional.of(new Paciente(6L,
                TipoDocumento.CC, "6", "Otro", "P", LocalDate.of(1990, 1, 1), null, null, "otro@x.com", 3L, 8L,
                EstadoAfiliacion.ACTIVO, true)));
    }

    private void luisEsMedico4() {
        when(usuarioRepository.buscarPorEmail("luis@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "luis@x.com", "h", Role.MEDICO, true)));
        when(medicoRepository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(medico(4L, true)));
    }

    private void guardarDevuelveArgumento() {
        when(repository.guardar(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            return c.id() == null
                    ? new Cita(1L, c.pacienteId(), c.medicoId(), c.especialidadId(), c.fechaHora(), c.estado(),
                            c.motivoCancelacion())
                    : c;
        });
    }

    private Cita capturarGuardada() {
        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(repository).guardar(captor.capture());
        return captor.getValue();
    }

    // ---------- crear ----------

    @Test
    void crearGuardaProgramadaYPublicaEvento() {
        pacienteValido();
        medicoValido();
        guardarDevuelveArgumento();

        Cita creada = service.crear(5L, 4L, 2L, HORA);

        assertEquals(1L, creada.id());
        assertEquals(EstadoCita.PROGRAMADA, creada.estado());
        ArgumentCaptor<RegistroCreadoEvento> evento = ArgumentCaptor.forClass(RegistroCreadoEvento.class);
        verify(eventoRegistroPuerto).publicar(evento.capture());
        assertEquals(RegistroCreadoEvento.TipoRegistro.CITA, evento.getValue().tipo());
        assertEquals("2026-12-01T10:00", evento.getValue().identificador());
    }

    @Test
    void crearParaMiUsaLaFichaDelPaciente() {
        anaEsPaciente5();
        pacienteValido();
        medicoValido();
        guardarDevuelveArgumento();

        service.crearParaMi("ana@x.com", 4L, 2L, HORA);

        assertEquals(5L, capturarGuardada().pacienteId());
    }

    @Test
    void crearParaMiSinFichaLanza404() {
        when(usuarioRepository.buscarPorEmail("ana@x.com")).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> service.crearParaMi("ana@x.com", 4L, 2L, HORA));
        assertEquals("El usuario no tiene ficha de paciente", ex.getMessage());
    }

    @Test
    void crearConPacienteInactivoLanza422() {
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.of(paciente(EstadoAfiliacion.ACTIVO, false)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, HORA));
        assertEquals("Paciente no encontrado o inactivo: 5", ex.getMessage());
    }

    @Test
    void crearConPacienteEnMoraLanza422() {
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.of(paciente(EstadoAfiliacion.MORA, true)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, HORA));
        assertEquals("El paciente no puede agendar: su afiliación está en MORA", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConEpsInactivaLanza422() {
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.of(paciente(EstadoAfiliacion.ACTIVO, true)));
        when(epsRepository.buscarPorId(3L)).thenReturn(Optional.of(new Eps(3L, "9", "EPS", false)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, HORA));
        assertEquals("La EPS del paciente no está activa", ex.getMessage());
    }

    @Test
    void crearConMedicoInactivoLanza422() {
        pacienteValido();
        when(medicoRepository.buscarPorId(4L)).thenReturn(Optional.of(medico(4L, false)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, HORA));
        assertEquals("Médico no encontrado o inactivo: 4", ex.getMessage());
    }

    @Test
    void crearConEspecialidadQueElMedicoNoAtiendeLanza422() {
        pacienteValido();
        medicoValido();

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 99L, HORA));
        assertEquals("El médico no atiende la especialidad indicada", ex.getMessage());
    }

    @Test
    void crearEnElPasadoOAhoraLanza422() {
        pacienteValido();
        medicoValido();

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, AHORA));
        assertEquals("La cita debe ser en una fecha y hora futura", ex.getMessage());
    }

    @Test
    void crearFueraDeHorarioLanza422() {
        pacienteValido();
        medicoValido();

        assertThrows(ReglaNegocioException.class,
                () -> service.crear(5L, 4L, 2L, LocalDateTime.of(2026, 12, 6, 10, 0)));
        verify(repository, never()).guardar(any());
    }

    @Test
    void crearConMedicoOcupadoLanza422() {
        pacienteValido();
        medicoValido();
        when(repository.medicoOcupado(4L, HORA, null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, HORA));
        assertEquals("El médico ya tiene una cita en ese horario", ex.getMessage());
    }

    @Test
    void crearConPacienteOcupadoLanza422() {
        pacienteValido();
        medicoValido();
        when(repository.pacienteOcupado(5L, HORA, null)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.crear(5L, 4L, 2L, HORA));
        assertEquals("El paciente ya tiene una cita en ese horario", ex.getMessage());
    }

    // ---------- reasignar ----------

    @Test
    void reasignarPorRecepcionCambiaMedicoYHoraExcluyendoseASiMisma() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        pacienteValido();
        when(medicoRepository.buscarPorId(8L)).thenReturn(Optional.of(medico(8L, true)));
        guardarDevuelveArgumento();

        service.reasignar(1L, 8L, HORA.plusHours(1), RECEPCION);

        Cita guardada = capturarGuardada();
        assertEquals(8L, guardada.medicoId());
        assertEquals(HORA.plusHours(1), guardada.fechaHora());
        verify(repository).medicoOcupado(8L, HORA.plusHours(1), 1L);
        verify(repository).pacienteOcupado(5L, HORA.plusHours(1), 1L);
    }

    @Test
    void reasignarSinMedicoConservaElActual() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        pacienteValido();
        medicoValido();
        guardarDevuelveArgumento();

        service.reasignar(1L, null, HORA.plusHours(1), RECEPCION);

        assertEquals(4L, capturarGuardada().medicoId());
    }

    @Test
    void reasignarCitaCanceladaLanza422() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.CANCELADA)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.reasignar(1L, null, HORA.plusHours(1), RECEPCION));
        assertEquals("Solo se pueden modificar citas programadas", ex.getMessage());
    }

    @Test
    void pacienteReasignaSuCitaConAnticipacion() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        anaEsPaciente5();
        pacienteValido();
        medicoValido();
        guardarDevuelveArgumento();

        service.reasignar(1L, null, HORA.plusHours(2), ANA);

        assertEquals(HORA.plusHours(2), capturarGuardada().fechaHora());
    }

    @Test
    void pacienteNoReasignaConMenosDeDosHoras() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(AHORA.plusMinutes(90), EstadoCita.PROGRAMADA)));
        anaEsPaciente5();

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.reasignar(1L, null, HORA.plusHours(2), ANA));
        assertEquals("Los cambios deben hacerse con al menos 2 horas de anticipación", ex.getMessage());
    }

    @Test
    void pacienteNoReasignaCitaAjena() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        otroEsPaciente6();

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> service.reasignar(1L, null, HORA.plusHours(2), OTRO_PACIENTE));
        assertEquals("No puede modificar una cita de otro paciente", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void medicoNoReasignaNiCancela() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));

        assertThrows(AccesoDenegadoException.class, () -> service.reasignar(1L, null, HORA.plusHours(1), DR_LUIS));
        assertThrows(AccesoDenegadoException.class, () -> service.cancelar(1L, "x", DR_LUIS));
    }

    @Test
    void reasignarCitaInexistenteLanza404() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> service.reasignar(1L, null, HORA, RECEPCION));
        assertEquals("Cita no encontrada: 1", ex.getMessage());
    }

    // ---------- cancelar ----------

    @Test
    void recepcionCancelaConMotivo() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(AHORA.plusMinutes(30), EstadoCita.PROGRAMADA)));
        guardarDevuelveArgumento();

        Cita cancelada = service.cancelar(1L, " Paciente enfermo ", RECEPCION);

        assertEquals(EstadoCita.CANCELADA, cancelada.estado());
        assertEquals("Paciente enfermo", cancelada.motivoCancelacion());
    }

    @Test
    void cancelarSinMotivoLanza422() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.cancelar(1L, "  ", RECEPCION));
        assertEquals("Debe indicar el motivo de la cancelación", ex.getMessage());
    }

    @Test
    void pacienteCancelaSuCitaConAnticipacion() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        anaEsPaciente5();
        guardarDevuelveArgumento();

        assertEquals(EstadoCita.CANCELADA, service.cancelar(1L, "Viaje", ANA).estado());
    }

    @Test
    void pacienteNoCancelaCitaAjena() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        otroEsPaciente6();

        assertThrows(AccesoDenegadoException.class, () -> service.cancelar(1L, "Viaje", OTRO_PACIENTE));
        verify(repository, never()).guardar(any());
    }

    @Test
    void cancelarCitaAtendidaLanza422() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.ATENDIDA)));

        assertThrows(ReglaNegocioException.class, () -> service.cancelar(1L, "x", RECEPCION));
    }

    // ---------- atender ----------

    @Test
    void medicoAsignadoAtiendeCitaYaIniciada() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(AHORA, EstadoCita.PROGRAMADA)));
        luisEsMedico4();
        guardarDevuelveArgumento();

        assertEquals(EstadoCita.ATENDIDA, service.atender(1L, DR_LUIS).estado());
    }

    @Test
    void atenderAntesDeLaHoraLanza422() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        luisEsMedico4();

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.atender(1L, DR_LUIS));
        assertEquals("La cita aún no ha comenzado", ex.getMessage());
    }

    @Test
    void otroMedicoNoAtiende() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(new Cita(1L, 5L, 8L, 2L, AHORA, null, null)));
        luisEsMedico4();

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class, () -> service.atender(1L, DR_LUIS));
        assertEquals("Solo el médico asignado puede atender la cita", ex.getMessage());
    }

    @Test
    void recepcionNoAtiende() {
        when(repository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(AHORA, EstadoCita.PROGRAMADA)));

        assertThrows(AccesoDenegadoException.class, () -> service.atender(1L, RECEPCION));
    }

    // ---------- consultas ----------

    @Test
    void obtenerPermiteDuenosYPersonal() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        anaEsPaciente5();
        luisEsMedico4();

        assertEquals(1L, service.obtener(1L, RECEPCION).id());
        assertEquals(1L, service.obtener(1L, ANA).id());
        assertEquals(1L, service.obtener(1L, DR_LUIS).id());
    }

    @Test
    void obtenerCitaAjenaLanza403() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(cita(HORA, EstadoCita.PROGRAMADA)));
        otroEsPaciente6();

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> service.obtener(1L, OTRO_PACIENTE));
        assertEquals("No tiene acceso a esta cita", ex.getMessage());
    }

    @Test
    void misCitasDePacienteYMedico() {
        anaEsPaciente5();
        luisEsMedico4();
        Cita hoy = cita(HORA, EstadoCita.PROGRAMADA);
        Cita manana = new Cita(2L, 5L, 4L, 2L, HORA.plusDays(1), null, null);
        when(repository.listarPorPaciente(5L)).thenReturn(List.of(manana, hoy));
        when(repository.listarPorMedico(4L)).thenReturn(List.of(hoy, manana));

        assertEquals(List.of(manana, hoy), service.misCitas(ANA, null));
        assertEquals(List.of(hoy), service.misCitas(DR_LUIS, HORA.toLocalDate()));
    }

    @Test
    void misCitasParaPersonalLanza403() {
        assertThrows(AccesoDenegadoException.class, () -> service.misCitas(RECEPCION, null));
    }

    @Test
    void agendaDelDiaFiltraPorMedicoYPaciente() {
        Cita a = cita(HORA, EstadoCita.PROGRAMADA);
        Cita b = new Cita(2L, 6L, 8L, 2L, HORA, null, null);
        LocalDateTime inicio = HORA.toLocalDate().atStartOfDay();
        when(repository.listarEntre(inicio, inicio.plusDays(1))).thenReturn(List.of(a, b));

        assertEquals(List.of(a, b), service.agendaDelDia(HORA.toLocalDate(), null, null));
        assertEquals(List.of(b), service.agendaDelDia(HORA.toLocalDate(), 8L, null));
        assertEquals(List.of(a), service.agendaDelDia(HORA.toLocalDate(), null, 5L));
    }

    @Test
    void disponibilidadExcluyeOcupadosYPasados() {
        medicoValido();
        LocalDateTime inicio = AHORA.toLocalDate().atStartOfDay();
        when(repository.bloquesOcupadosMedico(4L, inicio, inicio.plusDays(1))).thenReturn(List.of(HORA));

        List<LocalDateTime> libres = service.disponibilidad(4L, AHORA.toLocalDate());

        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 30), libres.get(0));
        assertEquals(false, libres.contains(HORA));
        assertEquals(false, libres.contains(AHORA));
        assertEquals(16, libres.size());
    }

    @Test
    void disponibilidadDeMedicoInexistenteLanza404() {
        when(medicoRepository.buscarPorId(4L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.disponibilidad(4L, AHORA.toLocalDate()));
    }
}

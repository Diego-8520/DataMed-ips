package com.clinica.medica.application.services;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.model.DatosAtencion;
import com.clinica.medica.application.ports.output.CitaRepositoryPort;
import com.clinica.medica.application.ports.output.MedicoRepositoryPort;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.RegistroClinicoRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.AccesoDenegadoException;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.RegistroClinico;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoriaClinicaServiceTest {
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 20);
    private static final LocalDateTime HORA_CITA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private static final Actor DR_LUIS = new Actor("luis@x.com", Role.MEDICO);
    private static final Actor DR_OTRO = new Actor("otro@x.com", Role.MEDICO);
    private static final Actor ANA = new Actor("ana@x.com", Role.PACIENTE);
    private static final Actor PEDRO = new Actor("pedro@x.com", Role.PACIENTE);
    private static final Actor RECEPCION = new Actor("rec@x.com", Role.RECEPCIONISTA);
    private static final DatosAtencion DATOS =
            new DatosAtencion("Dolor de cabeza", "Normal", "Migraña", "g43.9", "Acetaminofén", null);

    @Mock
    private RegistroClinicoRepositoryPort repository;
    @Mock
    private CitaRepositoryPort citaRepository;
    @Mock
    private MedicoRepositoryPort medicoRepository;
    @Mock
    private PacienteRepositoryPort pacienteRepository;
    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    private HistoriaClinicaService service;

    @BeforeEach
    void setUp() {
        service = new HistoriaClinicaService(repository, citaRepository, medicoRepository, pacienteRepository,
                usuarioRepository, Clock.fixed(AHORA.atZone(BOGOTA).toInstant(), BOGOTA));
    }

    private static Medico medico(Long id) {
        return new Medico(id, TipoDocumento.CC, "2", "Luis", "G", "TP", null, 9L, Set.of(2L), true);
    }

    private static Paciente paciente(Long id, Long usuarioId) {
        return new Paciente(id, TipoDocumento.CC, "1", "Ana", "P", LocalDate.of(1990, 1, 1), null, null,
                "ana@x.com", 3L, usuarioId, EstadoAfiliacion.ACTIVO, true);
    }

    private static Cita cita(Long medicoId, LocalDateTime hora, EstadoCita estado) {
        return new Cita(1L, 5L, medicoId, 2L, hora, estado, null);
    }

    private static RegistroClinico registro(Long id, Long pacienteId, Long medicoId) {
        return new RegistroClinico(id, 1L, pacienteId, medicoId, HORA_CITA, "Dolor", null, "Migraña", "G43.9",
                "Reposo", null, AHORA, List.of());
    }

    private void luisEsMedico4() {
        when(usuarioRepository.buscarPorEmail("luis@x.com"))
                .thenReturn(Optional.of(new Usuario(9L, "luis@x.com", "h", Role.MEDICO, true)));
        when(medicoRepository.buscarActivoPorUsuarioId(9L)).thenReturn(Optional.of(medico(4L)));
    }

    private void otroEsMedico8() {
        when(usuarioRepository.buscarPorEmail("otro@x.com"))
                .thenReturn(Optional.of(new Usuario(10L, "otro@x.com", "h", Role.MEDICO, true)));
        when(medicoRepository.buscarActivoPorUsuarioId(10L)).thenReturn(Optional.of(medico(8L)));
    }

    private void anaEsPaciente5() {
        when(usuarioRepository.buscarPorEmail("ana@x.com"))
                .thenReturn(Optional.of(new Usuario(7L, "ana@x.com", "h", Role.PACIENTE, true)));
        when(pacienteRepository.buscarActivoPorUsuarioId(7L)).thenReturn(Optional.of(paciente(5L, 7L)));
    }

    private void pedroEsPaciente6() {
        when(usuarioRepository.buscarPorEmail("pedro@x.com"))
                .thenReturn(Optional.of(new Usuario(11L, "pedro@x.com", "h", Role.PACIENTE, true)));
        when(pacienteRepository.buscarActivoPorUsuarioId(11L)).thenReturn(Optional.of(paciente(6L, 11L)));
    }

    // ---------- registrar ----------

    @Test
    void registrarSobreCitaProgramadaLaMarcaAtendidaYGuardaRegistro() {
        luisEsMedico4();
        when(citaRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(4L, HORA_CITA, EstadoCita.PROGRAMADA)));
        when(repository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        RegistroClinico r = service.registrar(1L, DATOS, DR_LUIS);

        assertEquals(5L, r.pacienteId());
        assertEquals(4L, r.medicoId());
        assertEquals(HORA_CITA, r.fechaAtencion());
        assertEquals(AHORA, r.creadoEn());
        assertEquals("G43.9", r.codigoCie10());
        ArgumentCaptor<Cita> citaGuardada = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).guardar(citaGuardada.capture());
        assertEquals(EstadoCita.ATENDIDA, citaGuardada.getValue().estado());
    }

    @Test
    void registrarSobreCitaYaAtendidaNoLaVuelveAGuardar() {
        luisEsMedico4();
        when(citaRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(4L, HORA_CITA, EstadoCita.ATENDIDA)));
        when(repository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        service.registrar(1L, DATOS, DR_LUIS);

        verify(citaRepository, never()).guardar(any());
    }

    @Test
    void registrarCitaDeOtroMedicoLanza403() {
        otroEsMedico8();
        when(citaRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(4L, HORA_CITA, EstadoCita.PROGRAMADA)));

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> service.registrar(1L, DATOS, DR_OTRO));
        assertEquals("Solo el médico asignado puede registrar la atención", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void registrarCitaCanceladaLanza422() {
        luisEsMedico4();
        when(citaRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(4L, HORA_CITA, EstadoCita.CANCELADA)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.registrar(1L, DATOS, DR_LUIS));
        assertEquals("No se puede registrar la atención de una cita cancelada", ex.getMessage());
    }

    @Test
    void registrarCitaFuturaLanza422() {
        luisEsMedico4();
        when(citaRepository.buscarParaActualizar(1L))
                .thenReturn(Optional.of(cita(4L, AHORA.plusMinutes(10), EstadoCita.PROGRAMADA)));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.registrar(1L, DATOS, DR_LUIS));
        assertEquals("La cita aún no ha comenzado", ex.getMessage());
    }

    @Test
    void registrarDosVecesLanza422() {
        luisEsMedico4();
        when(citaRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(cita(4L, HORA_CITA, EstadoCita.ATENDIDA)));
        when(repository.existePorCita(1L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.registrar(1L, DATOS, DR_LUIS));
        assertEquals("La cita ya tiene registro clínico; use una nota aclaratoria", ex.getMessage());
        verify(repository, never()).guardar(any());
    }

    @Test
    void registrarSinCamposObligatoriosLanza422() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.registrar(1L,
                new DatosAtencion(" ", null, "Migraña", null, "Reposo", null), DR_LUIS));
        assertEquals("El motivo de consulta, el diagnóstico y el tratamiento son obligatorios", ex.getMessage());
    }

    @Test
    void registrarCitaInexistenteLanza404() {
        luisEsMedico4();
        when(citaRepository.buscarParaActualizar(1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.registrar(1L, DATOS, DR_LUIS));
    }

    @Test
    void noMedicoNoRegistra() {
        assertThrows(AccesoDenegadoException.class, () -> service.registrar(1L, DATOS, RECEPCION));
    }

    // ---------- consultar ----------

    @Test
    void medicoConRelacionVeHistoriaDelPaciente() {
        luisEsMedico4();
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.of(paciente(5L, 7L)));
        when(citaRepository.existeRelacionMedicoPaciente(4L, 5L)).thenReturn(true);
        when(repository.listarPorPaciente(5L)).thenReturn(List.of(registro(7L, 5L, 4L)));

        assertEquals(1, service.historiaDePaciente(5L, DR_LUIS).size());
    }

    @Test
    void medicoSinRelacionNoVeHistoria() {
        otroEsMedico8();
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.of(paciente(5L, 7L)));
        when(citaRepository.existeRelacionMedicoPaciente(8L, 5L)).thenReturn(false);

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> service.historiaDePaciente(5L, DR_OTRO));
        assertEquals("No tiene relación de atención con este paciente", ex.getMessage());
        verify(repository, never()).listarPorPaciente(anyLong());
    }

    @Test
    void historiaDePacienteInexistenteLanza404() {
        luisEsMedico4();
        when(pacienteRepository.buscarPorId(5L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.historiaDePaciente(5L, DR_LUIS));
    }

    @Test
    void personalNoVeContenidoClinico() {
        assertThrows(AccesoDenegadoException.class, () -> service.historiaDePaciente(5L, RECEPCION));
        assertThrows(AccesoDenegadoException.class, () -> service.obtener(7L, RECEPCION));
        assertThrows(AccesoDenegadoException.class, () -> service.miHistoria(RECEPCION));
    }

    @Test
    void pacienteVeSuHistoria() {
        anaEsPaciente5();
        when(repository.listarPorPaciente(5L)).thenReturn(List.of(registro(7L, 5L, 4L)));

        assertEquals(1, service.miHistoria(ANA).size());
    }

    @Test
    void obtenerPermiteAlPacienteDuenoYAlMedicoConRelacion() {
        when(repository.buscarPorId(7L)).thenReturn(Optional.of(registro(7L, 5L, 4L)));
        anaEsPaciente5();
        luisEsMedico4();
        when(citaRepository.existeRelacionMedicoPaciente(4L, 5L)).thenReturn(true);

        assertEquals(7L, service.obtener(7L, ANA).id());
        assertEquals(7L, service.obtener(7L, DR_LUIS).id());
    }

    @Test
    void obtenerRegistroAjenoLanza403() {
        when(repository.buscarPorId(7L)).thenReturn(Optional.of(registro(7L, 5L, 4L)));
        pedroEsPaciente6();

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class, () -> service.obtener(7L, PEDRO));
        assertEquals("No tiene acceso a este registro clínico", ex.getMessage());
    }

    // ---------- notas ----------

    @Test
    void autorAgregaNotaConFecha() {
        when(repository.buscarPorId(7L)).thenReturn(Optional.of(registro(7L, 5L, 4L)));
        luisEsMedico4();
        when(repository.agregarNota(any(Long.class), any())).thenAnswer(inv -> inv.getArgument(1));

        NotaAclaratoria nota = service.agregarNota(7L, " Corrige dosis ", DR_LUIS);

        assertEquals("Corrige dosis", nota.contenido());
        assertEquals(4L, nota.medicoId());
        assertEquals(AHORA, nota.creadoEn());
    }

    @Test
    void otroMedicoNoAgregaNota() {
        when(repository.buscarPorId(7L)).thenReturn(Optional.of(registro(7L, 5L, 4L)));
        otroEsMedico8();

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> service.agregarNota(7L, "x", DR_OTRO));
        assertEquals("Solo el médico autor puede agregar notas aclaratorias", ex.getMessage());
    }

    @Test
    void notaVaciaLanza422() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.agregarNota(7L, "  ", DR_LUIS));
        assertEquals("La nota aclaratoria no puede estar vacía", ex.getMessage());
    }

    @Test
    void notaSobreRegistroInexistenteLanza404() {
        when(repository.buscarPorId(7L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> service.agregarNota(7L, "x", DR_LUIS));
        assertEquals("Registro clínico no encontrado: 7", ex.getMessage());
    }
}

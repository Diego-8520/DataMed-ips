package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.CitaEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EpsEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.MedicoEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.PacienteEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CitaPersistenceAdapterTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final Set<EstadoCita> OCUPAN = Set.of(EstadoCita.PROGRAMADA, EstadoCita.ATENDIDA);

    @Mock
    private CitaJpaRepository repository;
    @Mock
    private PacienteJpaRepository pacienteRepository;
    @Mock
    private MedicoJpaRepository medicoRepository;
    @Mock
    private EspecialidadJpaRepository especialidadRepository;

    @InjectMocks
    private CitaPersistenceAdapter adapter;

    private static final EspecialidadEntity ESP = new EspecialidadEntity(2L, "Pediatría", true);
    private static final PacienteEntity PAC = new PacienteEntity(5L, TipoDocumento.CC, "1", "Ana", "P",
            LocalDate.of(1990, 1, 1), null, null, null, new EpsEntity(3L, "9", "EPS", true), null,
            EstadoAfiliacion.ACTIVO, true);
    private static final MedicoEntity MED = new MedicoEntity(4L, TipoDocumento.CC, "2", "Luis", "G", "TP",
            null, new UsuarioEntity(9L, "l@x.com", "h", Role.MEDICO, true), Set.of(ESP), true);

    private static Cita cita(EstadoCita estado) {
        return new Cita(1L, 5L, 4L, 2L, HORA, estado, estado == EstadoCita.CANCELADA ? "Viaje" : null);
    }

    private void referencias() {
        when(pacienteRepository.getReferenceById(5L)).thenReturn(PAC);
        when(medicoRepository.getReferenceById(4L)).thenReturn(MED);
        when(especialidadRepository.getReferenceById(2L)).thenReturn(ESP);
    }

    @Test
    void guardarCitaProgramadaOcupaBloques() {
        referencias();
        when(repository.save(any(CitaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(cita(EstadoCita.PROGRAMADA), adapter.guardar(cita(EstadoCita.PROGRAMADA)));

        ArgumentCaptor<CitaEntity> captor = ArgumentCaptor.forClass(CitaEntity.class);
        verify(repository).save(captor.capture());
        assertEquals(HORA, captor.getValue().getBloqueMedico());
        assertEquals(HORA, captor.getValue().getBloquePaciente());
    }

    @Test
    void guardarCitaCanceladaLiberaBloques() {
        referencias();
        when(repository.save(any(CitaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita guardada = adapter.guardar(cita(EstadoCita.CANCELADA));

        assertEquals("Viaje", guardada.motivoCancelacion());
        ArgumentCaptor<CitaEntity> captor = ArgumentCaptor.forClass(CitaEntity.class);
        verify(repository).save(captor.capture());
        assertNull(captor.getValue().getBloqueMedico());
        assertNull(captor.getValue().getBloquePaciente());
    }

    @Test
    void ocupacionUsaEstadosQueOcupanYExcluyeId() {
        when(repository.existsByMedico_IdAndFechaHoraAndEstadoInAndIdNot(4L, HORA, OCUPAN, 1L)).thenReturn(true);
        when(repository.existsByMedico_IdAndFechaHoraAndEstadoIn(4L, HORA, OCUPAN)).thenReturn(false);
        when(repository.existsByPaciente_IdAndFechaHoraAndEstadoInAndIdNot(5L, HORA, OCUPAN, 1L)).thenReturn(false);
        when(repository.existsByPaciente_IdAndFechaHoraAndEstadoIn(5L, HORA, OCUPAN)).thenReturn(true);

        assertTrue(adapter.medicoOcupado(4L, HORA, 1L));
        assertFalse(adapter.medicoOcupado(4L, HORA, null));
        assertFalse(adapter.pacienteOcupado(5L, HORA, 1L));
        assertTrue(adapter.pacienteOcupado(5L, HORA, null));
    }

    @Test
    void buscarParaActualizarUsaConsultaConBloqueo() {
        CitaEntity e = new CitaEntity(1L, PAC, MED, ESP, HORA, EstadoCita.PROGRAMADA, null);
        when(repository.findByIdParaActualizar(1L)).thenReturn(Optional.of(e));

        assertEquals(Optional.of(cita(EstadoCita.PROGRAMADA)), adapter.buscarParaActualizar(1L));
    }

    @Test
    void citasProgramadasPorMedicoYPaciente() {
        when(repository.existsByMedico_IdAndEstado(4L, EstadoCita.PROGRAMADA)).thenReturn(true);
        when(repository.existsByPaciente_IdAndEstado(5L, EstadoCita.PROGRAMADA)).thenReturn(false);

        assertTrue(adapter.existenProgramadasDeMedico(4L));
        assertFalse(adapter.existenProgramadasDePaciente(5L));
    }

    @Test
    void consultaParaActualizarBloqueaLaFila() throws Exception {
        var metodo = CitaJpaRepository.class.getMethod("findByIdParaActualizar", Long.class);
        assertEquals(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE,
                metodo.getAnnotation(org.springframework.data.jpa.repository.Lock.class).value());
    }

    @Test
    void consultasMapeanEntidades() {
        CitaEntity e = new CitaEntity(1L, PAC, MED, ESP, HORA, EstadoCita.PROGRAMADA, null);
        LocalDateTime desde = HORA.toLocalDate().atStartOfDay();
        when(repository.findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraAsc(desde, desde.plusDays(1)))
                .thenReturn(List.of(e));
        when(repository.findByPaciente_IdOrderByFechaHoraDesc(5L)).thenReturn(List.of(e));
        when(repository.findByMedico_IdOrderByFechaHoraAsc(4L)).thenReturn(List.of(e));
        when(repository.findById(1L)).thenReturn(Optional.of(e));
        when(repository.findByMedico_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThanAndEstadoIn(
                4L, desde, desde.plusDays(1), OCUPAN)).thenReturn(List.of(e));

        Cita esperada = cita(EstadoCita.PROGRAMADA);
        assertEquals(List.of(esperada), adapter.listarEntre(desde, desde.plusDays(1)));
        assertEquals(List.of(esperada), adapter.listarPorPaciente(5L));
        assertEquals(List.of(esperada), adapter.listarPorMedico(4L));
        assertEquals(Optional.of(esperada), adapter.buscarPorId(1L));
        assertEquals(List.of(HORA), adapter.bloquesOcupadosMedico(4L, desde, desde.plusDays(1)));
    }
}

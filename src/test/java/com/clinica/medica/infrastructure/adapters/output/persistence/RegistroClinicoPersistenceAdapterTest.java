package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.RegistroClinico;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.CitaEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EpsEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EspecialidadEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.MedicoEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.NotaAclaratoriaEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.PacienteEntity;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.RegistroClinicoEntity;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistroClinicoPersistenceAdapterTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final EspecialidadEntity ESP = new EspecialidadEntity(2L, "Pediatría", true);
    private static final PacienteEntity PAC = new PacienteEntity(5L, TipoDocumento.CC, "1", "Ana", "P",
            LocalDate.of(1990, 1, 1), null, null, null, new EpsEntity(3L, "9", "EPS", true), null,
            EstadoAfiliacion.ACTIVO, true);
    private static final MedicoEntity MED = new MedicoEntity(4L, TipoDocumento.CC, "2", "Luis", "G", "TP",
            null, new UsuarioEntity(9L, "l@x.com", "h", Role.MEDICO, true), Set.of(ESP), true);
    private static final CitaEntity CITA = new CitaEntity(1L, PAC, MED, ESP, HORA, EstadoCita.ATENDIDA, null);

    @Mock
    private RegistroClinicoJpaRepository repository;
    @Mock
    private NotaAclaratoriaJpaRepository notaRepository;
    @Mock
    private CitaJpaRepository citaRepository;
    @Mock
    private PacienteJpaRepository pacienteRepository;
    @Mock
    private MedicoJpaRepository medicoRepository;

    @InjectMocks
    private RegistroClinicoPersistenceAdapter adapter;

    private static RegistroClinico registro(Long id, List<NotaAclaratoria> notas) {
        return new RegistroClinico(id, 1L, 5L, 4L, HORA, "Dolor", null, "Migraña", "G43.9", "Reposo", null,
                HORA.plusMinutes(20), notas);
    }

    private static RegistroClinicoEntity entidad() {
        return new RegistroClinicoEntity(7L, CITA, PAC, MED, HORA, "Dolor", null, "Migraña", "G43.9", "Reposo",
                null, HORA.plusMinutes(20));
    }

    @Test
    void guardarResuelveReferenciasYMapea() {
        when(citaRepository.getReferenceById(1L)).thenReturn(CITA);
        when(pacienteRepository.getReferenceById(5L)).thenReturn(PAC);
        when(medicoRepository.getReferenceById(4L)).thenReturn(MED);
        when(repository.save(any(RegistroClinicoEntity.class))).thenReturn(entidad());

        assertEquals(registro(7L, List.of()), adapter.guardar(registro(null, null)));
    }

    @Test
    void buscarPorIdIncluyeNotasEnOrden() {
        RegistroClinicoEntity e = entidad();
        when(repository.findById(7L)).thenReturn(Optional.of(e));
        when(notaRepository.findByRegistro_IdOrderByCreadoEnAsc(7L)).thenReturn(List.of(
                new NotaAclaratoriaEntity(1L, e, MED, "Corrige dosis", HORA.plusHours(1))));

        RegistroClinico r = adapter.buscarPorId(7L).orElseThrow();

        assertEquals(List.of(new NotaAclaratoria(1L, 4L, "Corrige dosis", HORA.plusHours(1))), r.notas());
    }

    @Test
    void listarPorPacienteAgrupaNotasPorRegistro() {
        RegistroClinicoEntity e = entidad();
        when(repository.findByPaciente_IdOrderByFechaAtencionDesc(5L)).thenReturn(List.of(e));
        when(notaRepository.findByRegistro_IdInOrderByCreadoEnAsc(List.of(7L))).thenReturn(List.of(
                new NotaAclaratoriaEntity(1L, e, MED, "N1", HORA.plusHours(1))));

        List<RegistroClinico> lista = adapter.listarPorPaciente(5L);

        assertEquals(1, lista.size());
        assertEquals("N1", lista.get(0).notas().get(0).contenido());
    }

    @Test
    void listarPorPacienteSinRegistrosNoConsultaNotas() {
        when(repository.findByPaciente_IdOrderByFechaAtencionDesc(5L)).thenReturn(List.of());

        assertEquals(List.of(), adapter.listarPorPaciente(5L));
    }

    @Test
    void agregarNotaGuardaConReferencias() {
        RegistroClinicoEntity e = entidad();
        when(repository.getReferenceById(7L)).thenReturn(e);
        when(medicoRepository.getReferenceById(4L)).thenReturn(MED);
        when(notaRepository.save(any(NotaAclaratoriaEntity.class)))
                .thenReturn(new NotaAclaratoriaEntity(3L, e, MED, "Aclara", HORA.plusHours(2)));

        NotaAclaratoria nota = adapter.agregarNota(7L, new NotaAclaratoria(null, 4L, "Aclara", HORA.plusHours(2)));

        assertEquals(new NotaAclaratoria(3L, 4L, "Aclara", HORA.plusHours(2)), nota);
        ArgumentCaptor<NotaAclaratoriaEntity> captor = ArgumentCaptor.forClass(NotaAclaratoriaEntity.class);
        verify(notaRepository).save(captor.capture());
        assertEquals(e, captor.getValue().getRegistro());
    }

    @Test
    void guardarConIdExistenteSeRechazaParaNoSobrescribir() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> adapter.guardar(registro(7L, null)));
        org.mockito.Mockito.verifyNoInteractions(repository);
    }

    @Test
    void existePorCitaDelega() {
        when(repository.existsByCita_Id(1L)).thenReturn(true);
        assertTrue(adapter.existePorCita(1L));
    }
}

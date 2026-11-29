package com.clinica.medica.application.services;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.model.DatosAtencion;
import com.clinica.medica.application.ports.input.HistoriaClinicaUseCase;
import com.clinica.medica.application.ports.output.CitaRepositoryPort;
import com.clinica.medica.application.ports.output.MedicoRepositoryPort;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.RegistroClinicoRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.AccesoDenegadoException;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Cita;
import com.clinica.medica.domain.model.EstadoCita;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.RegistroClinico;
import com.clinica.medica.domain.model.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Historia clínica: solo el médico asignado registra, los registros no se editan (se aclaran con notas)
 * y el contenido clínico solo lo ven el paciente y los médicos con relación de atención.
 */
@Service
public class HistoriaClinicaService implements HistoriaClinicaUseCase {
    private final RegistroClinicoRepositoryPort repository;
    private final CitaRepositoryPort citaRepository;
    private final MedicoRepositoryPort medicoRepository;
    private final PacienteRepositoryPort pacienteRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final Clock clock;

    public HistoriaClinicaService(
            RegistroClinicoRepositoryPort repository,
            CitaRepositoryPort citaRepository,
            MedicoRepositoryPort medicoRepository,
            PacienteRepositoryPort pacienteRepository,
            UsuarioRepositoryPort usuarioRepository,
            Clock clock) {
        this.repository = repository;
        this.citaRepository = citaRepository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public RegistroClinico registrar(Long citaId, DatosAtencion datos, Actor actor) {
        if (vacio(datos.motivoConsulta()) || vacio(datos.diagnostico()) || vacio(datos.tratamiento())) {
            throw new ReglaNegocioException(
                    "El motivo de consulta, el diagnóstico y el tratamiento son obligatorios");
        }
        Medico medico = medicoActual(actor);
        Cita cita = citaRepository.buscarParaActualizar(citaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada: " + citaId));
        if (!medico.id().equals(cita.medicoId())) {
            throw new AccesoDenegadoException("Solo el médico asignado puede registrar la atención");
        }
        if (cita.estado() == EstadoCita.CANCELADA) {
            throw new ReglaNegocioException("No se puede registrar la atención de una cita cancelada");
        }
        if (cita.fechaHora().isAfter(ahora())) {
            throw new ReglaNegocioException("La cita aún no ha comenzado");
        }
        if (repository.existePorCita(citaId)) {
            throw new ReglaNegocioException("La cita ya tiene registro clínico; use una nota aclaratoria");
        }
        if (cita.estado() == EstadoCita.PROGRAMADA) {
            citaRepository.guardar(cita.atender());
        }
        return repository.guardar(new RegistroClinico(null, cita.id(), cita.pacienteId(), medico.id(),
                cita.fechaHora(), datos.motivoConsulta(), datos.examenFisico(), datos.diagnostico(),
                datos.codigoCie10(), datos.tratamiento(), datos.observaciones(), ahora(), List.of()));
    }

    @Override
    public List<RegistroClinico> historiaDePaciente(Long pacienteId, Actor actor) {
        Medico medico = medicoActual(actor);
        pacienteRepository.buscarPorId(pacienteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente no encontrado: " + pacienteId));
        if (!citaRepository.existeRelacionMedicoPaciente(medico.id(), pacienteId)) {
            throw new AccesoDenegadoException("No tiene relación de atención con este paciente");
        }
        return repository.listarPorPaciente(pacienteId);
    }

    @Override
    public List<RegistroClinico> miHistoria(Actor actor) {
        if (actor.rol() != Role.PACIENTE) {
            throw new AccesoDenegadoException("Solo el paciente consulta su propia historia");
        }
        return repository.listarPorPaciente(pacienteDe(actor.email()).id());
    }

    @Override
    public RegistroClinico obtener(Long id, Actor actor) {
        if (actor.rol() != Role.PACIENTE && actor.rol() != Role.MEDICO) {
            throw new AccesoDenegadoException("No tiene acceso a este registro clínico");
        }
        RegistroClinico registro = buscar(id);
        boolean permitido = actor.rol() == Role.PACIENTE
                ? pacienteDe(actor.email()).id().equals(registro.pacienteId())
                : citaRepository.existeRelacionMedicoPaciente(medicoActual(actor).id(), registro.pacienteId());
        if (!permitido) {
            throw new AccesoDenegadoException("No tiene acceso a este registro clínico");
        }
        return registro;
    }

    @Override
    @Transactional
    public NotaAclaratoria agregarNota(Long registroId, String contenido, Actor actor) {
        if (vacio(contenido)) {
            throw new ReglaNegocioException("La nota aclaratoria no puede estar vacía");
        }
        RegistroClinico registro = buscar(registroId);
        Medico medico = medicoActual(actor);
        if (!medico.id().equals(registro.medicoId())) {
            throw new AccesoDenegadoException("Solo el médico autor puede agregar notas aclaratorias");
        }
        return repository.agregarNota(registroId, new NotaAclaratoria(null, medico.id(), contenido, ahora()));
    }

    private RegistroClinico buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Registro clínico no encontrado: " + id));
    }

    private Medico medicoActual(Actor actor) {
        if (actor.rol() != Role.MEDICO) {
            throw new AccesoDenegadoException("Solo los médicos acceden a esta operación de historia clínica");
        }
        return usuarioRepository.buscarPorEmail(actor.email())
                .flatMap(u -> medicoRepository.buscarActivoPorUsuarioId(u.id()))
                .orElseThrow(() -> new AccesoDenegadoException("El usuario no tiene perfil de médico activo"));
    }

    private Paciente pacienteDe(String email) {
        return usuarioRepository.buscarPorEmail(email)
                .flatMap(u -> pacienteRepository.buscarActivoPorUsuarioId(u.id()))
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no tiene ficha de paciente"));
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(clock);
    }
}

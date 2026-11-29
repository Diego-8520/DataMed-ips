package com.clinica.medica.application.services;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.model.PoliticaCitas;
import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.input.CitaUseCase;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class CitaService implements CitaUseCase {
    private final CitaRepositoryPort repository;
    private final PacienteRepositoryPort pacienteRepository;
    private final MedicoRepositoryPort medicoRepository;
    private final EpsRepositoryPort epsRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final EventoRegistroPuerto eventoRegistroPuerto;
    private final HorarioAtencion horario;
    private final PoliticaCitas politica;
    private final Clock clock;

    public CitaService(
            CitaRepositoryPort repository,
            PacienteRepositoryPort pacienteRepository,
            MedicoRepositoryPort medicoRepository,
            EpsRepositoryPort epsRepository,
            UsuarioRepositoryPort usuarioRepository,
            EventoRegistroPuerto eventoRegistroPuerto,
            HorarioAtencion horario,
            PoliticaCitas politica,
            Clock clock) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.epsRepository = epsRepository;
        this.usuarioRepository = usuarioRepository;
        this.eventoRegistroPuerto = eventoRegistroPuerto;
        this.horario = horario;
        this.politica = politica;
        this.clock = clock;
    }

    // ---------- escrituras ----------

    @Override
    @Transactional
    public Cita crear(Long pacienteId, Long medicoId, Long especialidadId, LocalDateTime fechaHora) {
        validarAgendamiento(pacienteId, medicoId, especialidadId, fechaHora, null);
        Cita creada = repository.guardar(
                new Cita(null, pacienteId, medicoId, especialidadId, fechaHora, EstadoCita.PROGRAMADA, null));
        eventoRegistroPuerto.publicar(new RegistroCreadoEvento(
                RegistroCreadoEvento.TipoRegistro.CITA,
                creada.id(),
                creada.fechaHora().toString(),
                "Cita paciente " + creada.pacienteId() + " con médico " + creada.medicoId(),
                Instant.now(clock)));
        return creada;
    }

    @Override
    @Transactional
    public Cita crearParaMi(String email, Long medicoId, Long especialidadId, LocalDateTime fechaHora) {
        return crear(pacienteDe(email).id(), medicoId, especialidadId, fechaHora);
    }

    @Override
    @Transactional
    public Cita reasignar(Long id, Long medicoId, LocalDateTime fechaHora, Actor actor) {
        Cita cita = buscarParaActualizar(id);
        autorizarCambio(cita, actor, "No puede modificar una cita de otro paciente");
        Long nuevoMedico = medicoId == null ? cita.medicoId() : medicoId;
        validarAgendamiento(cita.pacienteId(), nuevoMedico, cita.especialidadId(), fechaHora, cita.id());
        return repository.guardar(cita.reprogramar(nuevoMedico, fechaHora));
    }

    @Override
    @Transactional
    public Cita cancelar(Long id, String motivo, Actor actor) {
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaNegocioException("Debe indicar el motivo de la cancelación");
        }
        Cita cita = buscarParaActualizar(id);
        autorizarCambio(cita, actor, "No puede cancelar una cita de otro paciente");
        return repository.guardar(cita.cancelar(motivo));
    }

    @Override
    @Transactional
    public Cita atender(Long id, Actor actor) {
        Cita cita = buscarParaActualizar(id);
        if (actor.rol() != Role.MEDICO || !medicoDe(actor.email()).id().equals(cita.medicoId())) {
            throw new AccesoDenegadoException("Solo el médico asignado puede atender la cita");
        }
        exigirProgramada(cita);
        if (cita.fechaHora().isAfter(ahora())) {
            throw new ReglaNegocioException("La cita aún no ha comenzado");
        }
        return repository.guardar(cita.atender());
    }

    // ---------- consultas ----------

    @Override
    public Cita obtener(Long id, Actor actor) {
        Cita cita = buscar(id);
        boolean permitido = switch (actor.rol()) {
            case ADMIN, RECEPCIONISTA -> true;
            case PACIENTE -> pacienteDe(actor.email()).id().equals(cita.pacienteId());
            case MEDICO -> medicoDe(actor.email()).id().equals(cita.medicoId());
        };
        if (!permitido) {
            throw new AccesoDenegadoException("No tiene acceso a esta cita");
        }
        return cita;
    }

    @Override
    public List<Cita> misCitas(Actor actor, LocalDate fecha) {
        List<Cita> citas = switch (actor.rol()) {
            case PACIENTE -> repository.listarPorPaciente(pacienteDe(actor.email()).id());
            case MEDICO -> repository.listarPorMedico(medicoDe(actor.email()).id());
            default -> throw new AccesoDenegadoException("El personal consulta la agenda del día");
        };
        return fecha == null
                ? citas
                : citas.stream().filter(c -> c.fechaHora().toLocalDate().equals(fecha)).toList();
    }

    @Override
    public List<Cita> agendaDelDia(LocalDate fecha, Long medicoId, Long pacienteId) {
        LocalDateTime inicio = fecha.atStartOfDay();
        return repository.listarEntre(inicio, inicio.plusDays(1)).stream()
                .filter(c -> medicoId == null || medicoId.equals(c.medicoId()))
                .filter(c -> pacienteId == null || pacienteId.equals(c.pacienteId()))
                .toList();
    }

    @Override
    public List<LocalDateTime> disponibilidad(Long medicoId, LocalDate fecha) {
        medicoRepository.buscarPorId(medicoId)
                .filter(Medico::activo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Médico no encontrado: " + medicoId));
        LocalDateTime inicio = fecha.atStartOfDay();
        Set<LocalDateTime> ocupados = new HashSet<>(
                repository.bloquesOcupadosMedico(medicoId, inicio, inicio.plusDays(1)));
        LocalDateTime ahora = ahora();
        return horario.bloques(fecha).stream()
                .filter(b -> b.isAfter(ahora))
                .filter(b -> !ocupados.contains(b))
                .toList();
    }

    // ---------- reglas ----------

    private void validarAgendamiento(Long pacienteId, Long medicoId, Long especialidadId,
            LocalDateTime fechaHora, Long excluirCitaId) {
        Paciente paciente = pacienteRepository.buscarPorId(pacienteId)
                .filter(Paciente::activo)
                .orElseThrow(() -> new ReglaNegocioException("Paciente no encontrado o inactivo: " + pacienteId));
        if (paciente.estadoAfiliacion() != EstadoAfiliacion.ACTIVO) {
            throw new ReglaNegocioException(
                    "El paciente no puede agendar: su afiliación está en " + paciente.estadoAfiliacion());
        }
        boolean epsActiva = epsRepository.buscarPorId(paciente.epsId()).map(Eps::activo).orElse(false);
        if (!epsActiva) {
            throw new ReglaNegocioException("La EPS del paciente no está activa");
        }
        Medico medico = medicoRepository.buscarPorId(medicoId)
                .filter(Medico::activo)
                .orElseThrow(() -> new ReglaNegocioException("Médico no encontrado o inactivo: " + medicoId));
        if (!medico.especialidadIds().contains(especialidadId)) {
            throw new ReglaNegocioException("El médico no atiende la especialidad indicada");
        }
        if (fechaHora == null || !fechaHora.isAfter(ahora())) {
            throw new ReglaNegocioException("La cita debe ser en una fecha y hora futura");
        }
        horario.validar(fechaHora);
        if (repository.medicoOcupado(medicoId, fechaHora, excluirCitaId)) {
            throw new ReglaNegocioException("El médico ya tiene una cita en ese horario");
        }
        if (repository.pacienteOcupado(pacienteId, fechaHora, excluirCitaId)) {
            throw new ReglaNegocioException("El paciente ya tiene una cita en ese horario");
        }
    }

    /** Personal puede siempre; el paciente solo sus citas y con anticipación; el médico nunca. */
    private void autorizarCambio(Cita cita, Actor actor, String mensajeAjena) {
        if (actor.rol() == Role.MEDICO) {
            throw new AccesoDenegadoException("El médico no puede reasignar ni cancelar citas");
        }
        if (actor.rol() == Role.PACIENTE && !Objects.equals(pacienteDe(actor.email()).id(), cita.pacienteId())) {
            throw new AccesoDenegadoException(mensajeAjena);
        }
        exigirProgramada(cita);
        int horas = politica.horasMinimasCambioPaciente();
        if (actor.rol() == Role.PACIENTE && ahora().plusHours(horas).isAfter(cita.fechaHora())) {
            throw new ReglaNegocioException(
                    "Los cambios deben hacerse con al menos " + horas + " horas de anticipación");
        }
    }

    private static void exigirProgramada(Cita cita) {
        if (cita.estado() != EstadoCita.PROGRAMADA) {
            throw new ReglaNegocioException("Solo se pueden modificar citas programadas");
        }
    }

    private Cita buscarParaActualizar(Long id) {
        return repository.buscarParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada: " + id));
    }

    private Cita buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada: " + id));
    }

    private Paciente pacienteDe(String email) {
        return usuarioRepository.buscarPorEmail(email)
                .flatMap(u -> pacienteRepository.buscarActivoPorUsuarioId(u.id()))
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no tiene ficha de paciente"));
    }

    private Medico medicoDe(String email) {
        return usuarioRepository.buscarPorEmail(email)
                .flatMap(u -> medicoRepository.buscarActivoPorUsuarioId(u.id()))
                .orElseThrow(() -> new AccesoDenegadoException("El usuario no tiene perfil de médico activo"));
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(clock);
    }
}

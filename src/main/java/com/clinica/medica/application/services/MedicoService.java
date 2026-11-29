package com.clinica.medica.application.services;

import com.clinica.medica.application.model.MedicoDetalle;
import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.input.MedicoUseCase;
import com.clinica.medica.application.ports.output.CitaRepositoryPort;
import com.clinica.medica.application.ports.output.EspecialidadRepositoryPort;
import com.clinica.medica.application.ports.output.EventoRegistroPuerto;
import com.clinica.medica.application.ports.output.MedicoRepositoryPort;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.RecursoNoEncontradoException;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Especialidad;
import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.domain.model.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MedicoService implements MedicoUseCase {
    private final MedicoRepositoryPort repository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final PacienteRepositoryPort pacienteRepository;
    private final EspecialidadRepositoryPort especialidadRepository;
    private final EventoRegistroPuerto eventoRegistroPuerto;
    private final CitaRepositoryPort citaRepository;

    public MedicoService(
            MedicoRepositoryPort repository,
            UsuarioRepositoryPort usuarioRepository,
            PacienteRepositoryPort pacienteRepository,
            EspecialidadRepositoryPort especialidadRepository,
            EventoRegistroPuerto eventoRegistroPuerto,
            CitaRepositoryPort citaRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteRepository = pacienteRepository;
        this.especialidadRepository = especialidadRepository;
        this.eventoRegistroPuerto = eventoRegistroPuerto;
        this.citaRepository = citaRepository;
    }

    @Override
    @Transactional
    public MedicoDetalle crear(Medico medico, String emailUsuario) {
        String email = Paciente.normalizarEmail(emailUsuario);
        Usuario cuenta = usuarioRepository.buscarPorEmail(email)
                .filter(Usuario::activo)
                .orElseThrow(() -> new ReglaNegocioException("No existe una cuenta activa con el correo " + email));
        if (cuenta.rol() != Role.PACIENTE) {
            throw new ReglaNegocioException("Solo se puede asignar el rol MEDICO a cuentas con rol PACIENTE");
        }
        if (repository.buscarActivoPorUsuarioId(cuenta.id()).isPresent()) {
            throw new ReglaNegocioException("La cuenta ya tiene un perfil de médico activo");
        }
        if (pacienteRepository.buscarActivoPorUsuarioId(cuenta.id()).isPresent()) {
            throw new ReglaNegocioException(
                    "La cuenta tiene una ficha de paciente activa; el médico necesita una cuenta propia");
        }
        validarDocumentoUnico(medico.tipoDocumento(), medico.numeroDocumento(), null);
        validarTarjetaUnica(medico.tarjetaProfesional(), null);
        List<Especialidad> especialidades = validarEspecialidades(medico.especialidadIds());

        Medico creado = repository.guardar(new Medico(null, medico.tipoDocumento(), medico.numeroDocumento(),
                medico.nombres(), medico.apellidos(), medico.tarjetaProfesional(), medico.telefono(),
                cuenta.id(), medico.especialidadIds(), true));
        usuarioRepository.guardar(cuenta.conRol(Role.MEDICO));

        eventoRegistroPuerto.publicar(new RegistroCreadoEvento(
                RegistroCreadoEvento.TipoRegistro.MEDICO,
                creado.id(),
                creado.tarjetaProfesional(),
                creado.nombreCompleto(),
                Instant.now()));
        return new MedicoDetalle(creado, especialidades);
    }

    @Override
    public List<MedicoDetalle> listar(Long especialidadId) {
        List<Medico> medicos = especialidadId == null
                ? repository.listarActivos()
                : repository.listarActivosPorEspecialidad(especialidadId);
        if (medicos.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = medicos.stream().flatMap(m -> m.especialidadIds().stream()).collect(Collectors.toSet());
        Map<Long, Especialidad> porId = especialidadRepository.buscarPorIds(ids).stream()
                .collect(Collectors.toMap(Especialidad::id, Function.identity()));
        return medicos.stream().map(m -> new MedicoDetalle(m, especialidadesDe(m, porId))).toList();
    }

    @Override
    public MedicoDetalle obtener(Long id) {
        return detalle(obtenerActivo(id));
    }

    @Override
    public MedicoDetalle obtenerPorEmailUsuario(String email) {
        return usuarioRepository.buscarPorEmail(email)
                .flatMap(usuario -> repository.buscarActivoPorUsuarioId(usuario.id()))
                .map(this::detalle)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario no tiene perfil de médico"));
    }

    @Override
    @Transactional
    public MedicoDetalle actualizar(Long id, Medico medico) {
        Medico actual = obtenerActivo(id);
        if (!actual.numeroDocumento().equals(medico.numeroDocumento())) {
            throw new ReglaNegocioException("El número de documento de un médico no se puede modificar");
        }
        validarDocumentoUnico(medico.tipoDocumento(), actual.numeroDocumento(), id);
        validarTarjetaUnica(medico.tarjetaProfesional(), id);
        List<Especialidad> especialidades = validarEspecialidades(medico.especialidadIds());

        Medico guardado = repository.guardar(new Medico(id, medico.tipoDocumento(), actual.numeroDocumento(),
                medico.nombres(), medico.apellidos(), medico.tarjetaProfesional(), medico.telefono(),
                actual.usuarioId(), medico.especialidadIds(), true));
        return new MedicoDetalle(guardado, especialidades);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Medico actual = obtenerActivo(id);
        if (citaRepository.existenProgramadasDeMedico(id)) {
            throw new ReglaNegocioException(
                    "El médico tiene citas programadas; reasígnelas o cancélelas antes de desactivarlo");
        }
        repository.guardar(actual.desactivado());
        usuarioRepository.buscarPorId(actual.usuarioId())
                .filter(cuenta -> cuenta.rol() == Role.MEDICO)
                .ifPresent(cuenta -> usuarioRepository.guardar(cuenta.conRol(Role.PACIENTE)));
    }

    private Medico obtenerActivo(Long id) {
        return repository.buscarPorId(id)
                .filter(Medico::activo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Médico no encontrado: " + id));
    }

    private MedicoDetalle detalle(Medico medico) {
        Map<Long, Especialidad> porId = especialidadRepository.buscarPorIds(medico.especialidadIds()).stream()
                .collect(Collectors.toMap(Especialidad::id, Function.identity()));
        return new MedicoDetalle(medico, especialidadesDe(medico, porId));
    }

    private static List<Especialidad> especialidadesDe(Medico medico, Map<Long, Especialidad> porId) {
        return medico.especialidadIds().stream()
                .map(porId::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Especialidad::nombre))
                .toList();
    }

    private List<Especialidad> validarEspecialidades(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ReglaNegocioException("Debe indicar al menos una especialidad");
        }
        List<Especialidad> activas = especialidadRepository.buscarPorIds(ids).stream()
                .filter(Especialidad::activo)
                .toList();
        Set<Long> invalidas = new TreeSet<>(ids);
        invalidas.removeAll(activas.stream().map(Especialidad::id).collect(Collectors.toCollection(HashSet::new)));
        if (!invalidas.isEmpty()) {
            throw new ReglaNegocioException("Especialidad no encontrada o inactiva: " + invalidas);
        }
        return activas.stream().sorted(Comparator.comparing(Especialidad::nombre)).toList();
    }

    private void validarDocumentoUnico(TipoDocumento tipo, String numero, Long excluirId) {
        if (repository.existeActivoPorDocumento(tipo, numero, excluirId)) {
            throw new ReglaNegocioException("Ya existe un médico activo con el documento " + tipo + " " + numero);
        }
    }

    private void validarTarjetaUnica(String tarjeta, Long excluirId) {
        if (repository.existeActivoPorTarjeta(tarjeta, excluirId)) {
            throw new ReglaNegocioException("Ya existe un médico activo con la tarjeta profesional " + tarjeta);
        }
    }
}

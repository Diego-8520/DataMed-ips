package com.clinica.medica.application.services;

import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.input.PacienteUseCase;
import com.clinica.medica.application.ports.output.CitaRepositoryPort;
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
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class PacienteService implements PacienteUseCase {
    private final PacienteRepositoryPort repository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final EpsRepositoryPort epsRepository;
    private final EventoRegistroPuerto eventoRegistroPuerto;
    private final CitaRepositoryPort citaRepository;

    public PacienteService(
            PacienteRepositoryPort repository,
            UsuarioRepositoryPort usuarioRepository,
            EpsRepositoryPort epsRepository,
            EventoRegistroPuerto eventoRegistroPuerto,
            CitaRepositoryPort citaRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.epsRepository = epsRepository;
        this.eventoRegistroPuerto = eventoRegistroPuerto;
        this.citaRepository = citaRepository;
    }

    @Override
    public Paciente crear(Paciente paciente) {
        validarEpsActiva(paciente.epsId());
        validarDocumentoUnico(paciente.tipoDocumento(), paciente.numeroDocumento(), null);
        validarEmailUnico(paciente.email(), null);

        Paciente creado = repository.guardar(new Paciente(null, paciente.tipoDocumento(),
                paciente.numeroDocumento(), paciente.nombres(), paciente.apellidos(),
                paciente.fechaNacimiento(), paciente.telefono(), paciente.direccion(),
                paciente.email(), paciente.epsId(),
                usuarioIdPorEmail(paciente.email(), paciente.numeroDocumento()),
                EstadoAfiliacion.ACTIVO, true));

        eventoRegistroPuerto.publicar(new RegistroCreadoEvento(
                RegistroCreadoEvento.TipoRegistro.PACIENTE,
                creado.id(),
                creado.tipoDocumento() + "-" + creado.numeroDocumento(),
                creado.nombreCompleto(),
                Instant.now()));
        return creado;
    }

    @Override
    public List<Paciente> listarActivos() {
        return repository.listarActivos();
    }

    @Override
    public Paciente obtener(Long id) {
        return repository.buscarPorId(id)
                .filter(Paciente::activo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente no encontrado: " + id));
    }

    @Override
    public Paciente buscarPorDocumento(TipoDocumento tipo, String numero) {
        return repository.buscarActivoPorDocumento(tipo, numero)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Paciente no encontrado: " + tipo + " " + numero));
    }

    @Override
    public Paciente obtenerPorEmailUsuario(String email) {
        return usuarioRepository.buscarPorEmail(email)
                .flatMap(usuario -> repository.buscarActivoPorUsuarioId(usuario.id()))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El usuario no tiene ficha de paciente"));
    }

    @Override
    public Paciente actualizar(Long id, Paciente paciente) {
        Paciente actual = obtener(id);
        if (!actual.numeroDocumento().equals(paciente.numeroDocumento())) {
            throw new ReglaNegocioException(
                    "El número de documento de un paciente no se puede modificar");
        }
        validarEpsActiva(paciente.epsId());
        validarDocumentoUnico(paciente.tipoDocumento(), actual.numeroDocumento(), id);
        validarEmailUnico(paciente.email(), id);

        Long usuarioId = actual.usuarioId() != null
                ? actual.usuarioId()
                : usuarioIdPorEmail(paciente.email(), paciente.numeroDocumento());

        return repository.guardar(new Paciente(id, paciente.tipoDocumento(),
                actual.numeroDocumento(), paciente.nombres(), paciente.apellidos(),
                paciente.fechaNacimiento(), paciente.telefono(), paciente.direccion(),
                paciente.email(), paciente.epsId(), usuarioId,
                actual.estadoAfiliacion(), actual.activo()));
    }

    @Override
    public Paciente cambiarEstadoAfiliacion(Long id, EstadoAfiliacion estado) {
        return repository.guardar(obtener(id).conEstado(estado));
    }

    @Override
    public void eliminar(Long id) {
        Paciente actual = obtener(id);
        if (citaRepository.existenProgramadasDePaciente(id)) {
            throw new ReglaNegocioException(
                    "El paciente tiene citas programadas; cancélelas antes de desactivarlo");
        }
        repository.guardar(actual.desactivado());
    }

    private void validarEpsActiva(Long epsId) {
        boolean activa = epsId != null && epsRepository.buscarPorId(epsId)
                .map(Eps::activo)
                .orElse(false);
        if (!activa) {
            throw new ReglaNegocioException("EPS no encontrada o inactiva: " + epsId);
        }
    }

    private void validarDocumentoUnico(TipoDocumento tipo, String numero, Long excluirId) {
        if (repository.existeActivoPorDocumento(tipo, numero, excluirId)) {
            throw new ReglaNegocioException(
                    "Ya existe un paciente activo con el documento " + tipo + " " + numero);
        }
    }

    private void validarEmailUnico(String email, Long excluirId) {
        if (email != null && repository.existeActivoPorEmail(email, excluirId)) {
            throw new ReglaNegocioException("Ya existe un paciente activo con el correo " + email);
        }
    }

    private Long usuarioIdPorEmail(String email, String numeroDocumento) {
        if (email == null) {
            return null;
        }
        return usuarioRepository.buscarPorEmail(email)
                .filter(usuario -> usuario.rol() == Role.PACIENTE)
                .filter(usuario -> numeroDocumento.equals(usuario.numeroDocumento()))
                .map(Usuario::id)
                .filter(usuarioId -> repository.buscarActivoPorUsuarioId(usuarioId).isEmpty())
                .orElse(null);
    }
}

package com.clinica.medica.application.services;

import com.clinica.medica.application.model.RegistroCreadoEvento;
import com.clinica.medica.application.ports.input.RegistrarUsuarioUseCase;
import com.clinica.medica.application.ports.output.EventoRegistroPuerto;
import com.clinica.medica.application.ports.output.PacienteRepositoryPort;
import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.Role;
import com.clinica.medica.domain.model.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class UsuarioService implements RegistrarUsuarioUseCase {
    private final UsuarioRepositoryPort usuarioRepository;
    private final EventoRegistroPuerto eventoRegistroPuerto;
    private final PacienteRepositoryPort pacienteRepository;

    public UsuarioService(
            UsuarioRepositoryPort usuarioRepository,
            EventoRegistroPuerto eventoRegistroPuerto,
            PacienteRepositoryPort pacienteRepository) {
        this.usuarioRepository = usuarioRepository;
        this.eventoRegistroPuerto = eventoRegistroPuerto;
        this.pacienteRepository = pacienteRepository;
    }

    @Override
    @Transactional
    public Usuario registrar(String emailIngresado, String passwordHash, String numeroDocumento) {
        String email = Paciente.normalizarEmail(emailIngresado);
        if (usuarioRepository.existePorEmail(email)) {
            throw new ReglaNegocioException("El correo ya está registrado");
        }

        Usuario nuevo = new Usuario(null, email, passwordHash, Role.PACIENTE, true, numeroDocumento);
        Usuario usuario = usuarioRepository.guardar(nuevo);

        pacienteRepository.buscarActivoPorEmailSinUsuario(email)
                .filter(paciente -> paciente.numeroDocumento().equals(nuevo.numeroDocumento()))
                .ifPresent(paciente -> pacienteRepository.guardar(paciente.conUsuario(usuario.id())));

        eventoRegistroPuerto.publicar(new RegistroCreadoEvento(
                RegistroCreadoEvento.TipoRegistro.USUARIO,
                usuario.id(),
                usuario.email(),
                null,
                Instant.now()));
        return usuario;
    }
}

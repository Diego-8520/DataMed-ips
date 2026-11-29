package com.clinica.medica.application.ports.output;

import com.clinica.medica.domain.model.Usuario;

import java.util.Optional;

public interface UsuarioRepositoryPort {
    boolean existePorEmail(String email);
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorEmail(String email);
    Optional<Usuario> buscarPorId(Long id);
}

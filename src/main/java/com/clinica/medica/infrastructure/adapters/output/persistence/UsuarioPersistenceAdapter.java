package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.UsuarioRepositoryPort;
import com.clinica.medica.domain.model.Usuario;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.UsuarioEntity;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {
    private final UsuarioJpaRepository repository;

    public UsuarioPersistenceAdapter(UsuarioJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existePorEmail(String email) {
        return repository.existsByEmailIgnoreCase(email);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return repository.findByEmailIgnoreCase(email).map(this::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        UsuarioEntity entity = new UsuarioEntity(
                usuario.id(),
                usuario.email(),
                usuario.password(),
                usuario.rol(),
                usuario.activo(),
                usuario.numeroDocumento());
        return toDomain(repository.save(entity));
    }

    private Usuario toDomain(UsuarioEntity e) {
        return new Usuario(e.getId(), e.getEmail(), e.getPassword(), e.getRol(), e.getActivo(),
                e.getNumeroDocumento());
    }
}

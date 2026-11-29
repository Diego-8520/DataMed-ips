package com.clinica.medica.domain.model;

public record Usuario(Long id, String email, String password, Role rol, Boolean activo, String numeroDocumento) {
    public Usuario {
        activo = activo == null || activo;
        numeroDocumento = numeroDocumento == null || numeroDocumento.isBlank() ? null : numeroDocumento.trim();
    }

    public Usuario conRol(Role nuevoRol) {
        return new Usuario(id, email, password, nuevoRol, activo, numeroDocumento);
    }

    public Usuario(Long id, String email, String password, Role rol, Boolean activo) {
        this(id, email, password, rol, activo, null);
    }
}

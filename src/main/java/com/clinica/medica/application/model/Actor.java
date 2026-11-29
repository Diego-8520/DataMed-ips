package com.clinica.medica.application.model;

import com.clinica.medica.domain.model.Role;

/** Quién hace la petición: correo de su cuenta y su rol. */
public record Actor(String email, Role rol) {
    public boolean esPersonal() {
        return rol == Role.ADMIN || rol == Role.RECEPCIONISTA;
    }
}

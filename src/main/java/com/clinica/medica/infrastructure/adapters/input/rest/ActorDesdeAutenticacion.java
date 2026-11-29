package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.domain.exceptions.AccesoDenegadoException;
import com.clinica.medica.domain.model.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Arrays;

/** Traduce la autenticación de Spring Security (autoridad ROLE_X) al Actor de la capa de aplicación. */
final class ActorDesdeAutenticacion {
    private ActorDesdeAutenticacion() {}

    static Actor de(Authentication auth) {
        if (auth == null) {
            throw new AccesoDenegadoException("Se requiere autenticación");
        }
        Role rol = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .filter(nombre -> Arrays.stream(Role.values()).anyMatch(r -> r.name().equals(nombre)))
                .map(Role::valueOf)
                .findFirst()
                .orElseThrow(() -> new AccesoDenegadoException("La cuenta no tiene un rol válido"));
        return new Actor(auth.getName(), rol);
    }
}

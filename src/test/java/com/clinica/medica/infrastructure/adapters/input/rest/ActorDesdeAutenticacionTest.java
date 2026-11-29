package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.domain.exceptions.AccesoDenegadoException;
import com.clinica.medica.domain.model.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ActorDesdeAutenticacionTest {
    @Test
    void traduceAutoridadRoleX() {
        var auth = new UsernamePasswordAuthenticationToken("ana@x.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_PACIENTE")));
        assertEquals(new Actor("ana@x.com", Role.PACIENTE), ActorDesdeAutenticacion.de(auth));
    }

    @Test
    void sinAutenticacionOSinRolValidoLanza403() {
        assertThrows(AccesoDenegadoException.class, () -> ActorDesdeAutenticacion.de(null));
        var raro = new UsernamePasswordAuthenticationToken("x", null, List.of(new SimpleGrantedAuthority("ROLE_OTRO")));
        assertThrows(AccesoDenegadoException.class, () -> ActorDesdeAutenticacion.de(raro));
    }
}

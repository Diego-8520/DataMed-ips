package com.clinica.medica.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UsuarioTest {
    @Test
    void conRolCambiaSoloElRol() {
        Usuario u = new Usuario(7L, "a@x.com", "hash", Role.PACIENTE, true, "123");
        assertEquals(new Usuario(7L, "a@x.com", "hash", Role.MEDICO, true, "123"), u.conRol(Role.MEDICO));
    }
}

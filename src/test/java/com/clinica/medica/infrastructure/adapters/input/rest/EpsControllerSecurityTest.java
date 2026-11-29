package com.clinica.medica.infrastructure.adapters.input.rest;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class EpsControllerSecurityTest {

    @Test
    void crearActualizarYEliminarRequierenAdmin() {
        for (String nombre : List.of("crear", "actualizar", "eliminar")) {
            Method method = Arrays.stream(EpsController.class.getMethods())
                    .filter(m -> m.getName().equals(nombre))
                    .findFirst()
                    .orElseThrow();
            PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
            assertNotNull(preAuthorize, nombre + " debe tener @PreAuthorize");
            assertEquals("hasRole('ADMIN')", preAuthorize.value(), nombre);
        }
    }
}

package com.clinica.medica.infrastructure.exceptions;

import com.clinica.medica.domain.exceptions.AccesoDenegadoException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void accesoDenegadoDevuelve403ConMensaje() {
        ApiError error = handler.accesoDenegado(new AccesoDenegadoException("No es tu cita"));
        assertEquals(403, error.status());
        assertEquals(List.of("No es tu cita"), error.messages());
    }

    @Test
    void conflictoDeIntegridadDevuelve409SinDetallesInternos() {
        ApiError error = handler.conflicto(new DataIntegrityViolationException("duplicate key uk_xyz"));
        assertEquals(409, error.status());
        assertEquals(List.of("La operación entra en conflicto con otro registro (por ejemplo, el horario acaba de ser tomado). Intente de nuevo."),
                error.messages());
    }
}

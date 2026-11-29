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
    void dobleReservaDevuelve409ConMensajeDeHorario() {
        ApiError error = handler.conflicto(new DataIntegrityViolationException("x",
                new RuntimeException("duplicate key value violates unique constraint \"uk_cita_bloque_medico\"")));
        assertEquals(409, error.status());
        assertEquals(List.of("El horario acaba de ser tomado por otra reserva. Consulte la disponibilidad e intente con otro bloque."),
                error.messages());
    }

    @Test
    void otrosConflictosDeIntegridadDevuelven409NeutroSinDetallesInternos() {
        ApiError error = handler.conflicto(new DataIntegrityViolationException("fk_xyz violated"));
        assertEquals(409, error.status());
        assertEquals(List.of("La operación entra en conflicto con datos existentes."), error.messages());
    }
}

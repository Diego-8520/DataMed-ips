package com.clinica.medica.domain.model;

import java.time.LocalDateTime;

/** Corrección o ampliación fechada de un registro clínico, que nunca se edita. */
public record NotaAclaratoria(Long id, Long medicoId, String contenido, LocalDateTime creadoEn) {
    public NotaAclaratoria {
        contenido = contenido == null || contenido.isBlank() ? null : contenido.trim();
    }
}

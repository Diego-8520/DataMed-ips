package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import java.time.LocalDateTime;

public record NotaAclaratoriaResponse(Long id, Long medicoId, String contenido, LocalDateTime creadoEn) {}

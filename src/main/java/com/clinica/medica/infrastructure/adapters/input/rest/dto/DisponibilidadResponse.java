package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DisponibilidadResponse(Long medicoId, LocalDate fecha, List<LocalDateTime> bloques) {}

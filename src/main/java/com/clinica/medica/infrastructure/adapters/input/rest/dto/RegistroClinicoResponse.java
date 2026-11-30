package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import java.time.LocalDateTime;
import java.util.List;

public record RegistroClinicoResponse(
        Long id,
        Long citaId,
        Long pacienteId,
        Long medicoId,
        LocalDateTime fechaAtencion,
        String motivoConsulta,
        String examenFisico,
        String diagnostico,
        String codigoCie10,
        String tratamiento,
        String observaciones,
        LocalDateTime creadoEn,
        List<NotaAclaratoriaResponse> notas) {}

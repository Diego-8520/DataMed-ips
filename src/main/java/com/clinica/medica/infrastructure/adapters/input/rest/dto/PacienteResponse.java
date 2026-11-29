package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.TipoDocumento;

import java.time.LocalDate;

public record PacienteResponse(
        Long id,
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String direccion,
        String email,
        Long epsId,
        EstadoAfiliacion estadoAfiliacion,
        boolean tieneUsuario,
        Boolean activo) {}

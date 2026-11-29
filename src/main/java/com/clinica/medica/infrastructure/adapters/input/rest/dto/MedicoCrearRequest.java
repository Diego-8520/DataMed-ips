package com.clinica.medica.infrastructure.adapters.input.rest.dto;

import com.clinica.medica.domain.model.TipoDocumento;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record MedicoCrearRequest(
        @NotNull(message = "El tipo de documento es obligatorio") TipoDocumento tipoDocumento,
        @NotBlank(message = "El número de documento es obligatorio") String numeroDocumento,
        @NotBlank(message = "Los nombres son obligatorios") String nombres,
        @NotBlank(message = "Los apellidos son obligatorios") String apellidos,
        @NotBlank(message = "La tarjeta profesional es obligatoria") String tarjetaProfesional,
        String telefono,
        @NotEmpty(message = "Debe indicar al menos una especialidad")
        Set<@NotNull(message = "Las especialidades no pueden ser nulas") Long> especialidadIds,
        @NotBlank(message = "El correo de la cuenta del médico es obligatorio")
        @Email(message = "El correo no es válido") String emailUsuario) {

    public MedicoRequest datos() {
        return new MedicoRequest(tipoDocumento, numeroDocumento, nombres, apellidos, tarjetaProfesional,
                telefono, especialidadIds);
    }
}

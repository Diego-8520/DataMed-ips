package com.clinica.medica.domain.model;

import java.time.LocalDate;
import java.util.Locale;

public record Paciente(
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
        Long usuarioId,
        EstadoAfiliacion estadoAfiliacion,
        Boolean activo) {

    public Paciente {
        activo = activo == null || activo;
        estadoAfiliacion = estadoAfiliacion == null ? EstadoAfiliacion.ACTIVO : estadoAfiliacion;
        email = normalizarEmail(email);
        numeroDocumento = recortar(numeroDocumento);
        nombres = recortar(nombres);
        apellidos = recortar(apellidos);
    }

    public static String normalizarEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.trim();
    }

    public Paciente conUsuario(Long nuevoUsuarioId) {
        return new Paciente(id, tipoDocumento, numeroDocumento, nombres, apellidos, fechaNacimiento,
                telefono, direccion, email, epsId, nuevoUsuarioId, estadoAfiliacion, activo);
    }

    public Paciente conEstado(EstadoAfiliacion nuevoEstado) {
        return new Paciente(id, tipoDocumento, numeroDocumento, nombres, apellidos, fechaNacimiento,
                telefono, direccion, email, epsId, usuarioId, nuevoEstado, activo);
    }

    public Paciente desactivado() {
        return new Paciente(id, tipoDocumento, numeroDocumento, nombres, apellidos, fechaNacimiento,
                telefono, direccion, email, epsId, null, estadoAfiliacion, false);
    }

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}

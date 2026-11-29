package com.clinica.medica.domain.model;

import java.util.Set;

public record Medico(
        Long id,
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidos,
        String tarjetaProfesional,
        String telefono,
        Long usuarioId,
        Set<Long> especialidadIds,
        Boolean activo) {

    public Medico {
        numeroDocumento = recortar(numeroDocumento);
        nombres = recortar(nombres);
        apellidos = recortar(apellidos);
        tarjetaProfesional = recortar(tarjetaProfesional);
        telefono = recortar(telefono);
        especialidadIds = especialidadIds == null ? Set.of() : Set.copyOf(especialidadIds);
        activo = activo == null || activo;
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.trim();
    }

    public Medico desactivado() {
        return new Medico(id, tipoDocumento, numeroDocumento, nombres, apellidos, tarjetaProfesional,
                telefono, usuarioId, especialidadIds, false);
    }

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}

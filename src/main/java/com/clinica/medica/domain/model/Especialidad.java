package com.clinica.medica.domain.model;

public record Especialidad(Long id, String nombre, Boolean activo) {
    public Especialidad {
        nombre = nombre == null ? null : nombre.trim();
        activo = activo == null || activo;
    }

    public Especialidad desactivada() {
        return new Especialidad(id, nombre, false);
    }
}

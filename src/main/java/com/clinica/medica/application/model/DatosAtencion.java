package com.clinica.medica.application.model;

/** Lo que el médico escribe al registrar la atención de una cita. */
public record DatosAtencion(
        String motivoConsulta,
        String examenFisico,
        String diagnostico,
        String codigoCie10,
        String tratamiento,
        String observaciones) {}

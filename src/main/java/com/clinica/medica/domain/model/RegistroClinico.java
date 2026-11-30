package com.clinica.medica.domain.model;

import com.clinica.medica.domain.exceptions.ReglaNegocioException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Registro inmutable del acto médico de una cita. Las correcciones van en notas aclaratorias. */
public record RegistroClinico(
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
        List<NotaAclaratoria> notas) {

    private static final Pattern CIE10 = Pattern.compile("[A-Z][0-9]{2}([0-9X]|[.][0-9]{1,2})?");

    public RegistroClinico {
        motivoConsulta = texto(motivoConsulta);
        examenFisico = texto(examenFisico);
        diagnostico = texto(diagnostico);
        tratamiento = texto(tratamiento);
        observaciones = texto(observaciones);
        codigoCie10 = cie10(codigoCie10);
        notas = notas == null ? List.of() : List.copyOf(notas);
    }

    public RegistroClinico conNotas(List<NotaAclaratoria> nuevasNotas) {
        return new RegistroClinico(id, citaId, pacienteId, medicoId, fechaAtencion, motivoConsulta, examenFisico,
                diagnostico, codigoCie10, tratamiento, observaciones, creadoEn, nuevasNotas);
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static String cie10(String valor) {
        String codigo = texto(valor);
        if (codigo == null) {
            return null;
        }
        codigo = codigo.toUpperCase(Locale.ROOT);
        if (!CIE10.matcher(codigo).matches()) {
            throw new ReglaNegocioException(
                    "Código CIE-10 inválido: " + codigo + " (formato esperado A00, A000, A00X, A00.0 o A00.00)");
        }
        return codigo;
    }
}

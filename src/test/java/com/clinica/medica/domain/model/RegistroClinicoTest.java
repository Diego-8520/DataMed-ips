package com.clinica.medica.domain.model;

import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RegistroClinicoTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private static RegistroClinico registro(String cie10, List<NotaAclaratoria> notas) {
        return new RegistroClinico(null, 1L, 5L, 4L, HORA, "  Dolor de cabeza ", "  ", " Migraña ", cie10,
                " Acetaminofén ", null, HORA.plusMinutes(20), notas);
    }

    @Test
    void recortaTextosYVaciosSonNull() {
        RegistroClinico r = registro(null, null);
        assertEquals("Dolor de cabeza", r.motivoConsulta());
        assertNull(r.examenFisico());
        assertEquals("Migraña", r.diagnostico());
        assertEquals("Acetaminofén", r.tratamiento());
        assertEquals(List.of(), r.notas());
    }

    @Test
    void cie10SeNormalizaYValida() {
        assertEquals("G43.9", registro(" g43.9 ", null).codigoCie10());
        assertEquals("J00", registro("j00", null).codigoCie10());
        assertEquals("A09.01", registro("A09.01", null).codigoCie10());
        assertEquals("I10X", registro("i10x", null).codigoCie10());
        assertEquals("K359", registro("K359", null).codigoCie10());
        assertNull(registro("  ", null).codigoCie10());
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> registro("XYZ", null));
        assertEquals("Código CIE-10 inválido: XYZ (formato esperado A00, A000, A00X, A00.0 o A00.00)", ex.getMessage());
    }

    @Test
    void notasSonCopiaInmutable() {
        List<NotaAclaratoria> notas = new ArrayList<>();
        notas.add(new NotaAclaratoria(1L, 4L, " Corrige dosis ", HORA));
        RegistroClinico r = registro(null, notas);
        notas.clear();
        assertEquals(1, r.notas().size());
        assertEquals("Corrige dosis", r.notas().get(0).contenido());
        assertThrows(UnsupportedOperationException.class, () -> r.notas().add(null));
    }

    @Test
    void conNotasDevuelveCopiaConLasNotas() {
        NotaAclaratoria nota = new NotaAclaratoria(1L, 4L, "x", HORA);
        assertEquals(List.of(nota), registro(null, null).conNotas(List.of(nota)).notas());
    }
}

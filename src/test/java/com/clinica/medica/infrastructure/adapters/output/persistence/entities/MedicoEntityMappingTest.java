package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MedicoEntityMappingTest {
    /**
     * Un médico desactivado conserva su fila; si usuario_id fuera único, volver a nombrar
     * médico a la misma cuenta fallaría con violación de restricción (500).
     */
    @Test
    void usuarioNoEsUnicoParaPermitirReactivarCuenta() throws Exception {
        Field usuario = MedicoEntity.class.getDeclaredField("usuario");
        assertNull(usuario.getAnnotation(OneToOne.class));
        assertNotNull(usuario.getAnnotation(ManyToOne.class));
        assertFalse(usuario.getAnnotation(JoinColumn.class).unique());
    }
}

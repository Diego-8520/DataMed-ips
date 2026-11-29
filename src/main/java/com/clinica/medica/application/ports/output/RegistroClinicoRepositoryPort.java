package com.clinica.medica.application.ports.output;

import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.RegistroClinico;

import java.util.List;
import java.util.Optional;

public interface RegistroClinicoRepositoryPort {
    /** Inserta un registro nuevo (los registros no se actualizan). */
    RegistroClinico guardar(RegistroClinico registro);
    /** Registro con sus notas aclaratorias en orden cronológico. */
    Optional<RegistroClinico> buscarPorId(Long id);
    boolean existePorCita(Long citaId);
    /** Registros del paciente, los más recientes primero, con sus notas. */
    List<RegistroClinico> listarPorPaciente(Long pacienteId);
    NotaAclaratoria agregarNota(Long registroId, NotaAclaratoria nota);
}

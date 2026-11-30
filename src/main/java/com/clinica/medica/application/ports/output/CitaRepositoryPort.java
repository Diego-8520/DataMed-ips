package com.clinica.medica.application.ports.output;

import com.clinica.medica.domain.model.Cita;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CitaRepositoryPort {
    Cita guardar(Cita cita);
    Optional<Cita> buscarPorId(Long id);
    /** Lee la cita bloqueando la fila hasta el fin de la transacción (para cambios de estado). */
    Optional<Cita> buscarParaActualizar(Long id);
    boolean existenProgramadasDeMedico(Long medicoId);
    boolean existenProgramadasDePaciente(Long pacienteId);
    /** Si el médico tiene o tuvo una cita no cancelada con el paciente. */
    boolean existeRelacionMedicoPaciente(Long medicoId, Long pacienteId);
    boolean medicoOcupado(Long medicoId, LocalDateTime fechaHora, Long excluirId);
    boolean pacienteOcupado(Long pacienteId, LocalDateTime fechaHora, Long excluirId);
    /** Citas con fechaHora en [desde, hasta), en orden cronológico. */
    List<Cita> listarEntre(LocalDateTime desde, LocalDateTime hasta);
    /** Citas del paciente, las más recientes primero. */
    List<Cita> listarPorPaciente(Long pacienteId);
    /** Citas del médico en orden cronológico. */
    List<Cita> listarPorMedico(Long medicoId);
    /** Horas en [desde, hasta) en las que el médico tiene una cita que ocupa el bloque. */
    List<LocalDateTime> bloquesOcupadosMedico(Long medicoId, LocalDateTime desde, LocalDateTime hasta);
}

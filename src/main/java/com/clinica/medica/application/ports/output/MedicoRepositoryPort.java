package com.clinica.medica.application.ports.output;

import com.clinica.medica.domain.model.Medico;
import com.clinica.medica.domain.model.TipoDocumento;

import java.util.List;
import java.util.Optional;

public interface MedicoRepositoryPort {
    Medico guardar(Medico medico);
    Optional<Medico> buscarPorId(Long id);
    List<Medico> listarActivos();
    List<Medico> listarActivosPorEspecialidad(Long especialidadId);
    boolean existeActivoPorDocumento(TipoDocumento tipo, String numero, Long excluirId);
    boolean existeActivoPorTarjeta(String tarjetaProfesional, Long excluirId);
    Optional<Medico> buscarActivoPorUsuarioId(Long usuarioId);
    boolean existeActivoConEspecialidad(Long especialidadId);
}

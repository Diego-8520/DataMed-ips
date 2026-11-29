package com.clinica.medica.application.ports.output;

import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.TipoDocumento;

import java.util.List;
import java.util.Optional;

public interface PacienteRepositoryPort {
    Paciente guardar(Paciente paciente);
    Optional<Paciente> buscarPorId(Long id);
    List<Paciente> listarActivos();
    Optional<Paciente> buscarActivoPorDocumento(TipoDocumento tipo, String numero);
    boolean existeActivoPorDocumento(TipoDocumento tipo, String numero, Long excluirId);
    boolean existeActivoPorEmail(String email, Long excluirId);
    Optional<Paciente> buscarActivoPorEmailSinUsuario(String email);
    Optional<Paciente> buscarActivoPorUsuarioId(Long usuarioId);
}

package com.clinica.medica.application.ports.input;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.Paciente;
import com.clinica.medica.domain.model.TipoDocumento;

import java.util.List;

public interface PacienteUseCase {
    Paciente crear(Paciente paciente);
    List<Paciente> listarActivos();
    Paciente obtener(Long id);
    Paciente buscarPorDocumento(TipoDocumento tipo, String numero);
    Paciente obtenerPorEmailUsuario(String email);
    Paciente actualizar(Long id, Paciente paciente);
    Paciente cambiarEstadoAfiliacion(Long id, EstadoAfiliacion estado);
    void eliminar(Long id);
}

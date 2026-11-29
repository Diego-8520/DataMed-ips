package com.clinica.medica.application.ports.input;

import com.clinica.medica.application.model.MedicoDetalle;
import com.clinica.medica.domain.model.Medico;

import java.util.List;

public interface MedicoUseCase {
    MedicoDetalle crear(Medico medico, String emailUsuario);
    List<MedicoDetalle> listar(Long especialidadId);
    MedicoDetalle obtener(Long id);
    MedicoDetalle obtenerPorEmailUsuario(String email);
    MedicoDetalle actualizar(Long id, Medico medico);
    void eliminar(Long id);
}

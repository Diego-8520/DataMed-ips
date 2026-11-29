package com.clinica.medica.application.ports.input;

import com.clinica.medica.application.model.Actor;
import com.clinica.medica.application.model.DatosAtencion;
import com.clinica.medica.domain.model.NotaAclaratoria;
import com.clinica.medica.domain.model.RegistroClinico;

import java.util.List;

public interface HistoriaClinicaUseCase {
    RegistroClinico registrar(Long citaId, DatosAtencion datos, Actor actor);
    List<RegistroClinico> historiaDePaciente(Long pacienteId, Actor actor);
    List<RegistroClinico> miHistoria(Actor actor);
    RegistroClinico obtener(Long id, Actor actor);
    NotaAclaratoria agregarNota(Long registroId, String contenido, Actor actor);
}

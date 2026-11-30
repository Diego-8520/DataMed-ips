package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.HistoriaClinicaUseCase;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.NotaAclaratoriaRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.NotaAclaratoriaResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.RegistroClinicoRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.RegistroClinicoResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.mapper.HistoriaClinicaMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/historia-clinica")
@Tag(name = "Historia clínica", description = "Registro del acto médico (inmutable, con notas aclaratorias)")
public class HistoriaClinicaController {
    private final HistoriaClinicaUseCase useCase;

    public HistoriaClinicaController(HistoriaClinicaUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/citas/{citaId}")
    @PreAuthorize("hasRole('MEDICO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar la atención de una cita (médico asignado; la cita pasa a ATENDIDA)")
    public RegistroClinicoResponse registrar(@PathVariable Long citaId,
            @Valid @RequestBody RegistroClinicoRequest request, Authentication auth) {
        return HistoriaClinicaMapper.toResponse(useCase.registrar(
                citaId, HistoriaClinicaMapper.toDatos(request), ActorDesdeAutenticacion.de(auth)));
    }

    @GetMapping("/pacientes/{pacienteId}")
    @PreAuthorize("hasRole('MEDICO')")
    @Operation(summary = "Historia clínica de un paciente (médico con relación de atención)")
    public List<RegistroClinicoResponse> historiaDePaciente(@PathVariable Long pacienteId, Authentication auth) {
        return useCase.historiaDePaciente(pacienteId, ActorDesdeAutenticacion.de(auth)).stream()
                .map(HistoriaClinicaMapper::toResponse).toList();
    }

    @GetMapping("/mia")
    @PreAuthorize("hasRole('PACIENTE')")
    @Operation(summary = "Mi historia clínica (paciente)")
    public List<RegistroClinicoResponse> miHistoria(Authentication auth) {
        return useCase.miHistoria(ActorDesdeAutenticacion.de(auth)).stream()
                .map(HistoriaClinicaMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PACIENTE','MEDICO')")
    @Operation(summary = "Obtener un registro clínico (paciente dueño o médico con relación)")
    public RegistroClinicoResponse obtener(@PathVariable Long id, Authentication auth) {
        return HistoriaClinicaMapper.toResponse(useCase.obtener(id, ActorDesdeAutenticacion.de(auth)));
    }

    @PostMapping("/{id}/notas")
    @PreAuthorize("hasRole('MEDICO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agregar nota aclaratoria (solo el médico autor)")
    public NotaAclaratoriaResponse agregarNota(@PathVariable Long id,
            @Valid @RequestBody NotaAclaratoriaRequest request, Authentication auth) {
        return HistoriaClinicaMapper.toResponse(
                useCase.agregarNota(id, request.contenido(), ActorDesdeAutenticacion.de(auth)));
    }
}

package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.CitaUseCase;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.CancelarCitaRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.CitaPropiaRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.CitaRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.CitaResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.DisponibilidadResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.ReasignarCitaRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.mapper.CitaMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/citas")
@Tag(name = "Citas", description = "Agendamiento, reasignación, cancelación y atención de citas")
public class CitaController {
    private final CitaUseCase useCase;

    public CitaController(CitaUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agendar cita para un paciente (recepción)")
    public CitaResponse crear(@Valid @RequestBody CitaRequest r) {
        return CitaMapper.toResponse(useCase.crear(r.pacienteId(), r.medicoId(), r.especialidadId(), r.fechaHora()));
    }

    @PostMapping("/mias")
    @PreAuthorize("hasRole('PACIENTE')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agendar una cita para mí (paciente)")
    public CitaResponse crearParaMi(@Valid @RequestBody CitaPropiaRequest r, Authentication auth) {
        return CitaMapper.toResponse(
                useCase.crearParaMi(auth.getName(), r.medicoId(), r.especialidadId(), r.fechaHora()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMIN')")
    @Operation(summary = "Agenda del día, opcionalmente por médico o paciente")
    public List<CitaResponse> agenda(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long medicoId,
            @RequestParam(required = false) Long pacienteId) {
        return useCase.agendaDelDia(fecha, medicoId, pacienteId).stream().map(CitaMapper::toResponse).toList();
    }

    @GetMapping("/mias")
    @PreAuthorize("hasAnyRole('PACIENTE','MEDICO')")
    @Operation(summary = "Mis citas (paciente) o mi agenda (médico)")
    public List<CitaResponse> misCitas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Authentication auth) {
        return useCase.misCitas(ActorDesdeAutenticacion.de(auth), fecha).stream()
                .map(CitaMapper::toResponse).toList();
    }

    @GetMapping("/disponibilidad")
    @Operation(summary = "Bloques libres de un médico en una fecha")
    public DisponibilidadResponse disponibilidad(
            @RequestParam Long medicoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return new DisponibilidadResponse(medicoId, fecha, useCase.disponibilidad(medicoId, fecha));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener cita (personal o involucrados)")
    public CitaResponse obtener(@PathVariable Long id, Authentication auth) {
        return CitaMapper.toResponse(useCase.obtener(id, ActorDesdeAutenticacion.de(auth)));
    }

    @PatchMapping("/{id}/reasignar")
    @PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMIN','PACIENTE')")
    @Operation(summary = "Reasignar médico y/o horario (misma especialidad)")
    public CitaResponse reasignar(@PathVariable Long id, @Valid @RequestBody ReasignarCitaRequest r,
            Authentication auth) {
        return CitaMapper.toResponse(
                useCase.reasignar(id, r.medicoId(), r.fechaHora(), ActorDesdeAutenticacion.de(auth)));
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('RECEPCIONISTA','ADMIN','PACIENTE')")
    @Operation(summary = "Cancelar cita con motivo")
    public CitaResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelarCitaRequest r,
            Authentication auth) {
        return CitaMapper.toResponse(useCase.cancelar(id, r.motivo(), ActorDesdeAutenticacion.de(auth)));
    }

    @PatchMapping("/{id}/atender")
    @PreAuthorize("hasRole('MEDICO')")
    @Operation(summary = "Marcar como atendida (médico asignado)")
    public CitaResponse atender(@PathVariable Long id, Authentication auth) {
        return CitaMapper.toResponse(useCase.atender(id, ActorDesdeAutenticacion.de(auth)));
    }
}

package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.PacienteUseCase;
import com.clinica.medica.domain.exceptions.ReglaNegocioException;
import com.clinica.medica.domain.model.TipoDocumento;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.EstadoAfiliacionRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.PacienteRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.PacienteResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.mapper.PacienteMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/pacientes")
@Tag(name = "Pacientes", description = "Registro y gestión de pacientes")
public class PacienteController {
    private static final String GESTION = "hasAnyRole('RECEPCIONISTA','ADMIN')";

    private final PacienteUseCase useCase;

    public PacienteController(PacienteUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    @PreAuthorize(GESTION)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar paciente")
    @ApiResponse(responseCode = "201", description = "Paciente registrado")
    public PacienteResponse crear(@Valid @RequestBody PacienteRequest request) {
        return PacienteMapper.toResponse(useCase.crear(PacienteMapper.toDomain(request)));
    }

    @GetMapping
    @PreAuthorize(GESTION)
    @Operation(summary = "Listar pacientes activos o buscar por documento")
    public List<PacienteResponse> listar(
            @RequestParam(required = false) TipoDocumento tipoDocumento,
            @RequestParam(required = false) String numeroDocumento) {
        boolean conTipo = tipoDocumento != null;
        boolean conNumero = numeroDocumento != null && !numeroDocumento.isBlank();
        if (conTipo != conNumero) {
            throw new ReglaNegocioException("Debe enviar tipoDocumento y numeroDocumento juntos");
        }
        if (conTipo) {
            return List.of(PacienteMapper.toResponse(
                    useCase.buscarPorDocumento(tipoDocumento, numeroDocumento.trim())));
        }
        return useCase.listarActivos().stream().map(PacienteMapper::toResponse).toList();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('PACIENTE')")
    @Operation(summary = "Consultar mi ficha de paciente")
    public PacienteResponse me(Principal principal) {
        return PacienteMapper.toResponse(useCase.obtenerPorEmailUsuario(principal.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize(GESTION)
    @Operation(summary = "Obtener paciente por ID")
    public PacienteResponse obtener(@PathVariable Long id) {
        return PacienteMapper.toResponse(useCase.obtener(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize(GESTION)
    @Operation(summary = "Actualizar datos del paciente (el número de documento no se puede cambiar)")
    public PacienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody PacienteRequest request) {
        return PacienteMapper.toResponse(useCase.actualizar(id, PacienteMapper.toDomain(id, request)));
    }

    @PatchMapping("/{id}/estado-afiliacion")
    @PreAuthorize(GESTION)
    @Operation(summary = "Cambiar estado de afiliación")
    public PacienteResponse cambiarEstadoAfiliacion(
            @PathVariable Long id, @Valid @RequestBody EstadoAfiliacionRequest request) {
        return PacienteMapper.toResponse(useCase.cambiarEstadoAfiliacion(id, request.estadoAfiliacion()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(GESTION)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desactivar paciente")
    @ApiResponse(responseCode = "204", description = "Paciente desactivado lógicamente")
    public void eliminar(@PathVariable Long id) {
        useCase.eliminar(id);
    }
}

package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.EspecialidadUseCase;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.EspecialidadRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.EspecialidadResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.mapper.EspecialidadMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/especialidades")
@Tag(name = "Especialidades", description = "Catálogo de especialidades médicas")
public class EspecialidadController {
    private final EspecialidadUseCase useCase;

    public EspecialidadController(EspecialidadUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear especialidad")
    public EspecialidadResponse crear(@Valid @RequestBody EspecialidadRequest request) {
        return EspecialidadMapper.toResponse(useCase.crear(EspecialidadMapper.toDomain(request)));
    }

    @GetMapping
    @Operation(summary = "Listar especialidades activas")
    public List<EspecialidadResponse> listar() {
        return useCase.listarActivas().stream().map(EspecialidadMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener especialidad por ID")
    public EspecialidadResponse obtener(@PathVariable Long id) {
        return EspecialidadMapper.toResponse(useCase.obtener(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar especialidad")
    public EspecialidadResponse actualizar(@PathVariable Long id, @Valid @RequestBody EspecialidadRequest request) {
        return EspecialidadMapper.toResponse(useCase.actualizar(id, EspecialidadMapper.toDomain(request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desactivar especialidad")
    public void eliminar(@PathVariable Long id) {
        useCase.eliminar(id);
    }
}

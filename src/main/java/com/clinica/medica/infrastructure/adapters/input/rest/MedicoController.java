package com.clinica.medica.infrastructure.adapters.input.rest;

import com.clinica.medica.application.ports.input.MedicoUseCase;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoCrearRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoRequest;
import com.clinica.medica.infrastructure.adapters.input.rest.dto.MedicoResponse;
import com.clinica.medica.infrastructure.adapters.input.rest.mapper.MedicoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/medicos")
@Tag(name = "Médicos", description = "Profesionales de la salud y sus especialidades")
public class MedicoController {
    private final MedicoUseCase useCase;

    public MedicoController(MedicoUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar médico sobre una cuenta existente (la cuenta pasa a rol MEDICO)")
    public MedicoResponse crear(@Valid @RequestBody MedicoCrearRequest request) {
        return MedicoMapper.toResponse(
                useCase.crear(MedicoMapper.toDomain(request.datos()), request.emailUsuario()), true);
    }

    @GetMapping
    @Operation(summary = "Listar médicos activos, opcionalmente por especialidad")
    public List<MedicoResponse> listar(
            @RequestParam(required = false) Long especialidadId, HttpServletRequest http) {
        boolean completa = esPersonal(http);
        return useCase.listar(especialidadId).stream()
                .map(detalle -> MedicoMapper.toResponse(detalle, completa))
                .toList();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('MEDICO')")
    @Operation(summary = "Consultar mi perfil de médico")
    public MedicoResponse me(Principal principal) {
        return MedicoMapper.toResponse(useCase.obtenerPorEmailUsuario(principal.getName()), true);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener médico por ID")
    public MedicoResponse obtener(@PathVariable Long id, HttpServletRequest http) {
        return MedicoMapper.toResponse(useCase.obtener(id), esPersonal(http));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar médico (el número de documento y la cuenta no cambian)")
    public MedicoResponse actualizar(@PathVariable Long id, @Valid @RequestBody MedicoRequest request) {
        return MedicoMapper.toResponse(useCase.actualizar(id, MedicoMapper.toDomain(request)), true);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desactivar médico (la cuenta vuelve a rol PACIENTE)")
    public void eliminar(@PathVariable Long id) {
        useCase.eliminar(id);
    }

    private static boolean esPersonal(HttpServletRequest http) {
        return http.isUserInRole("ADMIN") || http.isUserInRole("RECEPCIONISTA");
    }
}

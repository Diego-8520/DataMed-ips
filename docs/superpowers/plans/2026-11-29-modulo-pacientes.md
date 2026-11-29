# Módulo de Pacientes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Registro y gestión de pacientes por recepcionista, con EPS, estado de afiliación y vínculo opcional automático al usuario por correo.

**Architecture:** Hexagonal igual que EPS: record en `domain.model`, puertos + servicio en `application`, adaptador JPA + entidad en `infrastructure.adapters.output.persistence`, controller + DTOs + mapper en `infrastructure.adapters.input.rest`. Vínculo usuario↔paciente síncrono dentro de `UsuarioService.registrar` (`@Transactional`).

**Tech Stack:** Java 17, Spring Boot 4.1.1, Spring Data JPA, Spring Security (method security), JUnit 5 + Mockito, MockMvc (`@WebMvcTest`).

**Spec:** `docs/superpowers/specs/2026-11-29-modulo-pacientes-design.md`

## Global Constraints

- Java 17 (`<java.version>17</java.version>`), sin dependencias nuevas.
- Paquete raíz `com.clinica.medica`; nombres y mensajes en español.
- `RecursoNoEncontradoException` → 404; `ReglaNegocioException` → 422.
- Roles en `@PreAuthorize`: `hasAnyRole('RECEPCIONISTA','ADMIN')` para gestión; `hasRole('PACIENTE')` para `/me`.
- Correo normalizado: `trim().toLowerCase()`, vacío → `null`.
- Unicidad de documento y correo solo entre pacientes activos, validada en servicio.
- Ruta base `/api/v1/pacientes`.
- Comando de verificación: `.\mvnw.cmd test` (PowerShell). Termina en `BUILD SUCCESS`.

## Review Focus

1. Usuario registrado con mayúsculas (`Ana@X.com`) y paciente con `ana@x.com` → se vinculan igual (test en Task 5).
2. Paciente desactivado y re-registrado con el mismo documento → permitido (test en Task 4).
3. `PUT` que mueve paciente a EPS desactivada → 422 (test en Task 4).
4. `GET /pacientes?tipoDocumento=CC` sin `numeroDocumento` → 422 "Debe enviar tipoDocumento y numeroDocumento juntos" (test en Task 6).
5. Usuario `PACIENTE` sin ficha, o con ficha desactivada, llama `/me` → 404 (test en Task 4).
6. Paciente vinculado cambia su correo → sigue viendo su ficha en `/me` (vínculo por `usuarioId`) (test en Task 4).

---

### Task 1: Proteger PUT/DELETE de EPS con rol ADMIN

**Files:**
- Modify: `src/main/java/com/clinica/medica/infrastructure/adapters/input/rest/EpsController.java`
- Test: `src/test/java/com/clinica/medica/infrastructure/adapters/input/rest/EpsControllerSecurityTest.java`

**Interfaces:** ninguna nueva.

- [ ] **Step 1: Write failing test** — reflexión sobre anotaciones:

```java
@Test
void actualizarYEliminarRequierenAdmin() throws Exception {
    for (String m : List.of("actualizar", "eliminar", "crear")) {
        Method method = Arrays.stream(EpsController.class.getMethods())
                .filter(x -> x.getName().equals(m)).findFirst().orElseThrow();
        PreAuthorize pa = method.getAnnotation(PreAuthorize.class);
        assertNotNull(pa, m);
        assertEquals("hasRole('ADMIN')", pa.value());
    }
}
```

- [ ] **Step 2:** Run `.\mvnw.cmd test -Dtest=EpsControllerSecurityTest` → FAIL (`actualizar` sin anotación).
- [ ] **Step 3:** Agregar `@PreAuthorize("hasRole('ADMIN')")` a `actualizar` y `eliminar`.
- [ ] **Step 4:** Run same → PASS; luego `.\mvnw.cmd test` → `BUILD SUCCESS`.
- [ ] **Step 5: Commit** `fix(eps): restringir actualizar y eliminar EPS al rol ADMIN`

### Task 2: Modelo de dominio Paciente

**Files:**
- Create: `src/main/java/com/clinica/medica/domain/model/TipoDocumento.java`, `EstadoAfiliacion.java`, `Paciente.java`
- Test: `src/test/java/com/clinica/medica/domain/model/PacienteTest.java`

**Interfaces — Produces:**
- `enum TipoDocumento { CC, TI, CE, PA, RC }`
- `enum EstadoAfiliacion { ACTIVO, INACTIVO, MORA }`
- `record Paciente(Long id, TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos, LocalDate fechaNacimiento, String telefono, String direccion, String email, Long epsId, Long usuarioId, EstadoAfiliacion estadoAfiliacion, Boolean activo)`
- Métodos de copia: `Paciente conUsuario(Long usuarioId)`, `Paciente conEstado(EstadoAfiliacion e)`, `Paciente desactivado()`, `String nombreCompleto()` (`nombres + " " + apellidos`).

- [ ] **Step 1: Failing tests:**
  - `constructorAplicaDefaults`: `activo=null`, `estadoAfiliacion=null` → `true`, `ACTIVO`.
  - `emailSeNormaliza`: `"  Ana@X.COM "` → `"ana@x.com"`; `"   "` → `null`; `null` → `null`.
  - `copiasCambianSoloSuCampo`: `conUsuario(9L).usuarioId()==9L`, `conEstado(MORA)`, `desactivado().activo()==false`, resto igual (`assertEquals` sobre los demás campos).
- [ ] **Step 2:** `.\mvnw.cmd test -Dtest=PacienteTest` → FAIL (compilación).
- [ ] **Step 3:** Implementar enums y record (constructor compacto hace defaults y normalización).
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5: Commit** `feat(pacientes): agregar modelo de dominio Paciente`

### Task 3: Persistencia de pacientes

**Files:**
- Create: `.../persistence/entities/PacienteEntity.java`, `.../persistence/PacienteJpaRepository.java`, `.../persistence/PacientePersistenceAdapter.java`, `.../application/ports/output/PacienteRepositoryPort.java`
- Modify: `.../application/ports/output/UsuarioRepositoryPort.java`, `.../persistence/UsuarioJpaRepository.java`, `.../persistence/UsuarioPersistenceAdapter.java`
- Test: `src/test/java/com/clinica/medica/infrastructure/adapters/output/persistence/PacientePersistenceAdapterTest.java`, extender `UsuarioPersistenceAdapterTest.java`

(`...` = `src/main/java/com/clinica/medica/infrastructure/adapters/output` o `src/main/java/com/clinica/medica` según corresponda.)

**Interfaces — Produces:**

```java
public interface PacienteRepositoryPort {
    Paciente guardar(Paciente paciente);
    Optional<Paciente> buscarPorId(Long id);
    List<Paciente> listarActivos();
    Optional<Paciente> buscarActivoPorDocumento(TipoDocumento tipo, String numero);
    boolean existeActivoPorDocumento(TipoDocumento tipo, String numero, Long excluirId); // excluirId null = no excluir
    boolean existeActivoPorEmail(String email, Long excluirId);
    Optional<Paciente> buscarActivoPorEmailSinUsuario(String email);
    Optional<Paciente> buscarActivoPorUsuarioId(Long usuarioId);
}
// UsuarioRepositoryPort: + Optional<Usuario> buscarPorEmail(String email);  // ignore case
```

- `PacienteEntity` tabla `pacientes`: enums `@Enumerated(STRING)`; `@ManyToOne(optional=false, fetch=LAZY) @JoinColumn(name="eps_id") EpsEntity eps`; `@OneToOne(fetch=LAZY) @JoinColumn(name="usuario_id", unique=true) UsuarioEntity usuario` (nullable); `fecha_nacimiento` `LocalDate`; constructor completo + getters, mismo estilo que `EpsEntity`.
- `PacienteJpaRepository`: derivados `findAllByActivoTrue`, `findByTipoDocumentoAndNumeroDocumentoAndActivoTrue`, `existsByTipoDocumentoAndNumeroDocumentoAndActivoTrue`, `existsByTipoDocumentoAndNumeroDocumentoAndActivoTrueAndIdNot`, `existsByEmailAndActivoTrue`, `existsByEmailAndActivoTrueAndIdNot`, `findFirstByEmailAndActivoTrueAndUsuarioIsNull`, `findByUsuario_IdAndActivoTrue`.
- Adaptador: inyecta `PacienteJpaRepository`, `EpsJpaRepository`, `UsuarioJpaRepository`; `toEntity` usa `getReferenceById(epsId)` y, si `usuarioId != null`, `getReferenceById(usuarioId)`; `toDomain` lee `getEps().getId()` y `getUsuario()==null ? null : getUsuario().getId()`.
- `UsuarioJpaRepository`: + `Optional<UsuarioEntity> findByEmailIgnoreCase(String email)`.

- [ ] **Step 1: Failing tests** (Mockito, estilo `EpsPersistenceAdapterTest`):
  - `guardarResuelveReferenciasYMapeaIds`: `epsRepo.getReferenceById(3L)` → `new EpsEntity(3L,…)`, `usuarioRepo.getReferenceById(9L)` → entidad id 9; `save` devuelve entidad → resultado `epsId()==3L`, `usuarioId()==9L`.
  - `guardarSinUsuarioNoConsultaUsuarios`: `usuarioId=null` → `verify(usuarioRepo, never()).getReferenceById(any())`; resultado `usuarioId()==null`.
  - `existeActivoPorDocumentoUsaIdNotCuandoHayExcluir`: `excluirId=5L` → llama `...AndIdNot(CC,"123",5L)`; `null` → llama versión sin `IdNot`.
  - `UsuarioPersistenceAdapterTest.buscarPorEmailIgnoraMayusculas`: `findByEmailIgnoreCase("ana@x.com")` → mapeado a `Usuario`.
- [ ] **Step 2:** `.\mvnw.cmd test -Dtest="PacientePersistenceAdapterTest,UsuarioPersistenceAdapterTest"` → FAIL.
- [ ] **Step 3:** Implementar puerto, entidad, repositorio, adaptador; agregar `buscarPorEmail` al puerto y adaptador de usuario.
- [ ] **Step 4:** Run → PASS; `.\mvnw.cmd test` → `BUILD SUCCESS`.
- [ ] **Step 5: Commit** `feat(pacientes): agregar persistencia JPA de pacientes`

### Task 4: Caso de uso y servicio de pacientes

**Files:**
- Create: `src/main/java/com/clinica/medica/application/ports/input/PacienteUseCase.java`, `src/main/java/com/clinica/medica/application/services/PacienteService.java`
- Modify: `src/main/java/com/clinica/medica/application/model/RegistroCreadoEvento.java` (agregar `PACIENTE` a `TipoRegistro`)
- Test: `src/test/java/com/clinica/medica/application/services/PacienteServiceTest.java`

**Interfaces:**
- Consumes: `PacienteRepositoryPort`, `UsuarioRepositoryPort.buscarPorEmail`, `EpsRepositoryPort.buscarPorId`, `EventoRegistroPuerto.publicar` (Task 3, existentes).
- Produces:

```java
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
```

Mensajes (exactos): `"Paciente no encontrado: " + id`, `"EPS no encontrada o inactiva: " + epsId`, `"Ya existe un paciente activo con el documento " + tipo + " " + numero`, `"Ya existe un paciente activo con el correo " + email`, `"El número de documento de un paciente no se puede modificar"`, `"El usuario no tiene ficha de paciente"`.

Reglas: ver spec § Aplicación. EPS inexistente o inactiva → `ReglaNegocioException`. `obtener`/`actualizar`/`cambiarEstadoAfiliacion`/`eliminar` sobre paciente inexistente o inactivo → `RecursoNoEncontradoException`. Evento en `crear`: `new RegistroCreadoEvento(PACIENTE, creado.id(), tipo + "-" + numero, creado.nombreCompleto(), Instant.now())`. `actualizar` conserva `usuarioId`, `estadoAfiliacion` y `activo` del paciente actual. En `actualizar`: número de documento distinto al actual → 422 (inmutable); tipo de documento puede cambiar (revalida unicidad tipo+número con `excluirId=id`); correo puede cambiar siempre (revalida unicidad con `excluirId=id`), con usuario vinculado el vínculo se mantiene y no se toca el `Usuario`; sin usuario, si el nuevo correo coincide con un usuario se vincula.

- [ ] **Step 1: Failing tests** (`@Mock` los cuatro puertos, `@InjectMocks PacienteService`):
  - `crearSinUsuarioExistenteGuardaYPublicaEvento`: evento tipo `PACIENTE`, identificador `"CC-123"`, nombre `"Ana Pérez"`; `usuarioId()==null`; estado `ACTIVO`.
  - `crearConCorreoDeUsuarioExistenteLoVincula`: `buscarPorEmail("ana@x.com")` → usuario 9 → guardado con `usuarioId==9L`.
  - `crearConEpsInactivaLanza422` y `crearConEpsInexistenteLanza422` → `ReglaNegocioException`, `verify(repo, never()).guardar(any())`.
  - `crearConDocumentoDuplicadoLanza422`; `crearConCorreoDuplicadoLanza422`.
  - `crearPermiteDocumentoDePacienteDesactivado`: `existeActivoPorDocumento(...)` → false → guarda (Review Focus 2).
  - `actualizarAEpsInactivaLanza422` (Review Focus 3).
  - `actualizarCambiandoNumeroDocumentoLanza422`: actual `"123"`, request `"999"` → `ReglaNegocioException`, `never().guardar`.
  - `actualizarCambiandoTipoDocumentoConservaNumero`: actual `RC-123`, request `TI-123` → guardado `tipoDocumento()==TI`.
  - `actualizarCambiandoCorreoConUsuarioVinculadoMantieneVinculo`: actual `usuarioId=9L`, correo nuevo → guardado con correo nuevo y `usuarioId()==9L`; `verify(usuarioRepository, never()).guardar(any())`.
  - `actualizarConCorreoDeOtroPacienteActivoLanza422`.
  - `actualizarSinUsuarioConCorreoDeUsuarioLoVincula`.
  - `actualizarConservaEstadoAfiliacion`: actual `MORA`, request `ACTIVO` → guardado `MORA`.
  - `cambiarEstadoAfiliacionGuardaNuevoEstado`.
  - `eliminarDesactiva`: guardado con `activo()==false`.
  - `obtenerPacienteInactivoLanza404`.
  - `obtenerPorEmailUsuarioSinFichaLanza404` (usuario existe, `buscarActivoPorUsuarioId` vacío) y `obtenerPorEmailUsuarioInexistenteLanza404` (Review Focus 5).
- [ ] **Step 2:** `.\mvnw.cmd test -Dtest=PacienteServiceTest` → FAIL.
- [ ] **Step 3:** Implementar `PacienteService` (`@Service`, constructor injection).
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5: Commit** `feat(pacientes): agregar servicio de pacientes con reglas de negocio`

### Task 5: Vincular paciente al registrarse

**Files:**
- Modify: `src/main/java/com/clinica/medica/application/services/UsuarioService.java`
- Test: `src/test/java/com/clinica/medica/application/services/UsuarioServiceTest.java`

**Interfaces — Consumes:** `PacienteRepositoryPort.buscarActivoPorEmailSinUsuario`, `guardar`, `Paciente.conUsuario`.

- [ ] **Step 1: Failing tests** (agregar `@Mock PacienteRepositoryPort pacienteRepository`):
  - `registrarVinculaPacienteExistente`: paciente sin usuario con `ana@x.com` → `guardar` llamado con `usuarioId()==7L`.
  - `registrarConMayusculasVinculaPaciente`: email `"Ana@X.com"` → consulta `buscarActivoPorEmailSinUsuario("ana@x.com")` (Review Focus 1).
  - `registrarSinPacienteNoGuardaPacientes`: vacío → `verify(pacienteRepository, never()).guardar(any())`.
- [ ] **Step 2:** `.\mvnw.cmd test -Dtest=UsuarioServiceTest` → FAIL.
- [ ] **Step 3:** Agregar dependencia al constructor; tras guardar usuario, buscar con email normalizado (`trim().toLowerCase()`) y guardar `conUsuario(usuario.id())`; anotar `registrar` con `@Transactional` (`org.springframework.transaction.annotation`).
- [ ] **Step 4:** Run → PASS (incluye tests previos de la clase).
- [ ] **Step 5: Commit** `feat(pacientes): vincular ficha de paciente al registrar usuario`

### Task 6: API REST de pacientes

**Files:**
- Create: `.../rest/PacienteController.java`, `.../rest/dto/PacienteRequest.java`, `.../rest/dto/EstadoAfiliacionRequest.java`, `.../rest/dto/PacienteResponse.java`, `.../rest/mapper/PacienteMapper.java` (bajo `src/main/java/com/clinica/medica/infrastructure/adapters/input`)
- Test: `src/test/java/com/clinica/medica/infrastructure/adapters/input/rest/PacienteControllerTest.java`, `.../rest/mapper/PacienteMapperTest.java`

**Interfaces:**
- Consumes: `PacienteUseCase` (Task 4).
- Produces:
  - `record PacienteRequest(@NotNull TipoDocumento tipoDocumento, @NotBlank String numeroDocumento, @NotBlank String nombres, @NotBlank String apellidos, @NotNull @Past LocalDate fechaNacimiento, String telefono, String direccion, @Email String email, @NotNull Long epsId)`
  - `record EstadoAfiliacionRequest(@NotNull EstadoAfiliacion estadoAfiliacion)`
  - `record PacienteResponse(Long id, TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos, LocalDate fechaNacimiento, String telefono, String direccion, String email, Long epsId, EstadoAfiliacion estadoAfiliacion, boolean tieneUsuario, Boolean activo)`
  - `PacienteMapper.toDomain(PacienteRequest)`, `toDomain(Long id, PacienteRequest)`, `toResponse(Paciente)`.

Endpoints y roles: tabla de la spec § REST. `GET /me` usa `@AuthenticationPrincipal UserDetails user` → `useCase.obtenerPorEmailUsuario(user.getUsername())`. `GET /` con params opcionales `tipoDocumento`, `numeroDocumento`: ambos → `List.of(buscarPorDocumento(...))` (404 propaga); ninguno → `listarActivos()`; solo uno → `ReglaNegocioException("Debe enviar tipoDocumento y numeroDocumento juntos")`. Tag OpenAPI `"Pacientes"`.

- [ ] **Step 1: Failing tests** (`@WebMvcTest(PacienteController.class)`, `addFilters=false`, mocks `PacienteUseCase`, `JwtService`, `UserDetailsService` como `EpsControllerTest`):
  - `crearDevuelve201`: `$.id`, `$.estadoAfiliacion == "ACTIVO"`, `$.tieneUsuario == false`.
  - `crearSinDocumentoDevuelve400`.
  - `listarSinFiltrosDevuelveActivos`; `buscarPorDocumentoDevuelveListaDeUno`.
  - `buscarConSoloTipoDocumentoDevuelve422` (Review Focus 4).
  - `cambiarEstadoDevuelve200`: PATCH `{"estadoAfiliacion":"MORA"}` → `$.estadoAfiliacion=="MORA"`.
  - `eliminarDevuelve204`.
  - `meDevuelveFichaDelUsuario`: con `.with(user("ana@x.com").roles("PACIENTE"))` → `verify(useCase).obtenerPorEmailUsuario("ana@x.com")`.
  - `rolesDeEndpoints` (reflexión como Task 1): `me` → `hasRole('PACIENTE')`; resto → `hasAnyRole('RECEPCIONISTA','ADMIN')`.
  - `PacienteMapperTest`: `toResponse` con `usuarioId=9L` → `tieneUsuario==true`; `toDomain(5L, req).id()==5L`.
- [ ] **Step 2:** `.\mvnw.cmd test -Dtest="PacienteControllerTest,PacienteMapperTest"` → FAIL.
- [ ] **Step 3:** Implementar DTOs, mapper, controller.
- [ ] **Step 4:** Run → PASS; `.\mvnw.cmd test` → `BUILD SUCCESS`.
- [ ] **Step 5: Commit** `feat(pacientes): exponer API REST de pacientes`

### Task 7: Documentación y verificación final

**Files:**
- Modify: `README.md`

- [ ] **Step 1:** Mover "Módulo de Pacientes" a Módulos Implementados (registro por recepcionista, estado de afiliación, vínculo automático por correo, `/me`); agregar al flujo de pruebas: asignar rol `RECEPCIONISTA` en Supabase y ejemplo de los endpoints de pacientes.
- [ ] **Step 2:** `.\mvnw.cmd test` → `BUILD SUCCESS`, 0 fallos.
- [ ] **Step 3: Commit** `docs: documentar modulo de pacientes en README`

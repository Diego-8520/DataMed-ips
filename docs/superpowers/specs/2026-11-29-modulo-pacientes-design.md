# Módulo de Pacientes — Diseño

Fecha: 2026-11-29

## Intención

La IPS atiende pacientes en ventanilla. La recepcionista necesita registrar a cada paciente con su EPS y su estado de afiliación (`ACTIVO`, `INACTIVO`, `MORA`) sin depender de que el paciente tenga cuenta en la app. Si el paciente crea cuenta (antes o después), su usuario queda vinculado a la ficha para que pueda consultarla. El estado de afiliación será la base del futuro módulo de Citas.

## Objetivos

- CRUD de pacientes con borrado lógico, siguiendo el patrón hexagonal del módulo EPS.
- Registro y gestión por `RECEPCIONISTA` y `ADMIN`.
- Cambio explícito del estado de afiliación en un endpoint propio.
- Vínculo opcional y automático paciente ↔ usuario por correo.
- El `PACIENTE` autenticado consulta su propia ficha.
- Pruebas unitarias al nivel de las existentes (servicio, controller, adaptador, mapper).

## No objetivos

- Gestión de roles por API (el rol `RECEPCIONISTA` se asigna a mano en Supabase, como hoy `ADMIN`).
- Paginación y filtros avanzados del listado.
- Caché Redis para pacientes (datos sensibles y cambiantes).
- Historial de cambios de afiliación.
- Edición de la ficha por el propio paciente.

## Anti-objetivos

- Que la ventanilla quede bloqueada porque el paciente no tiene cuenta.
- Que un paciente pueda ver la ficha de otro.
- Pacientes duplicados por documento.
- Pacientes apuntando a una EPS inexistente o desactivada.

## Restricciones

- Java 17, Spring Boot 4.1.1, arquitectura hexagonal existente (`domain` / `application` / `infrastructure`).
- Esquema gestionado por `ddl-auto: update` en Supabase (sin migraciones).
- Errores por `GlobalExceptionHandler`: `RecursoNoEncontradoException` → 404, `ReglaNegocioException` → 422 (mismo criterio que el correo duplicado actual).

## Enfoques considerados

| Enfoque | Qué es | Pros | Contras |
|---|---|---|---|
| **A (elegido)** | Vínculo síncrono; relaciones JPA (`@ManyToOne` EPS, `@OneToOne` usuario opcional) | Integridad en BD, vínculo inmediato y consistente, fácil de probar con Mockito | `UsuarioService` depende de un puerto de pacientes |
| B | Vínculo asíncrono vía evento RabbitMQ `USUARIO` | Desacople Usuario/Paciente | Vínculo con retraso, se pierde si RabbitMQ cae, exige broker para probar |
| C | Como A pero con ids sueltos sin relaciones JPA | Mapeo simple | Sin integridad referencial en BD |

Se eligió **A**: es lo más predecible para un flujo de ventanilla y calza con la estructura actual. RabbitMQ ya está demostrado con el evento de registro.

## Diseño

### Dominio (`domain.model`)

- `TipoDocumento` enum: `CC`, `TI`, `CE`, `PA`, `RC`.
- `EstadoAfiliacion` enum: `ACTIVO`, `INACTIVO`, `MORA`.
- `Paciente` record: `id`, `tipoDocumento`, `numeroDocumento`, `nombres`, `apellidos`, `fechaNacimiento` (`LocalDate`), `telefono`, `direccion`, `email` (opcional), `epsId`, `usuarioId` (opcional), `estadoAfiliacion`, `activo`. Constructor compacto: `activo` por defecto `true`, `estadoAfiliacion` por defecto `ACTIVO`, `email` normalizado (trim + minúsculas, vacío → `null`).

El dominio referencia EPS y usuario por id; las relaciones JPA viven solo en la entidad.

### Aplicación

Puertos de entrada:
- `PacienteUseCase`: `crear`, `listarActivos`, `obtener(id)`, `buscarPorDocumento(tipo, numero)`, `obtenerPorEmailUsuario(email)`, `actualizar(id, paciente)`, `cambiarEstadoAfiliacion(id, estado)`, `eliminar(id)`.

Puertos de salida:
- `PacienteRepositoryPort`: `guardar`, `buscarPorId`, `listarActivos`, `buscarActivoPorDocumento`, `existeActivoPorDocumento(tipo, numero, excluirId)`, `existeActivoPorEmail(email, excluirId)`, `buscarActivoPorEmailSinUsuario(email)`, `buscarActivoPorUsuarioId`.
- `UsuarioRepositoryPort`: se agrega `buscarPorEmail(email)` → `Optional<Usuario>` (sin distinguir mayúsculas).

`PacienteService` (reglas):
- **Crear:** EPS debe existir y estar activa (vía `EpsRepositoryPort`), si no 422. Documento (tipo + número) único entre pacientes activos, si no 422. Correo, si viene, único entre pacientes activos, si no 422. Si existe un usuario con ese correo, se asigna `usuarioId`. Estado inicial `ACTIVO`. Publica `RegistroCreadoEvento` con nuevo `TipoRegistro.PACIENTE` (identificador = `CC-123`, nombre = nombres + apellidos).
- **Actualizar:** paciente debe existir y estar activo (404). El **número de documento es inmutable**: si el request trae otro número, 422. El **tipo de documento sí puede cambiar** (p. ej. RC → TI → CC al crecer el paciente, mismo número); se revalida unicidad tipo + número excluyendo su propio id. El **correo puede cambiar** siempre, validando unicidad entre activos excluyendo su propio id. Si el paciente ya tiene usuario vinculado, el vínculo se mantiene (es por `usuarioId`, no por correo) y el correo de inicio de sesión del usuario no se toca. Si no tiene usuario y el nuevo correo coincide con uno, se vincula. Validación de EPS igual que en crear. El estado de afiliación no cambia por esta vía.
- **Cambiar estado de afiliación:** paciente activo existente; guarda el nuevo estado.
- **Eliminar:** borrado lógico (`activo = false`). Libera documento y correo para un nuevo registro.
- **Obtener / buscar:** solo pacientes activos; si no, 404.
- **Mi ficha:** busca el usuario por correo y luego el paciente activo por `usuarioId`; si no hay, 404.

`UsuarioService.registrar` (cambio): tras guardar el usuario, busca `buscarActivoPorEmailSinUsuario(email)` y, si existe, guarda el paciente con `usuarioId`. Se marca `@Transactional` para que usuario y vínculo queden juntos.

### Vínculo protegido por documento (decisión del usuario, post-revisión)

La revisión final detectó que vincular solo por correo no verificado permite que alguien que conozca el correo de un paciente vea su ficha. Regla única para todos los puntos de vínculo (crear paciente, actualizar paciente, registrar usuario): **una cuenta se vincula a una ficha solo si el correo coincide Y el número de documento declarado por la cuenta coincide con el de la ficha**, y la cuenta no tiene ya otra ficha activa.

- `Usuario` gana `numeroDocumento` (opcional, recortado). `POST /api/v1/auth/register` acepta `numeroDocumento` opcional; las cuentas de personal pueden omitirlo.
- Si el correo coincide pero el documento falta o no coincide, la cuenta se crea igual y simplemente no se vincula, sin error ni mensaje distinto (no revela que existe un paciente con ese correo).
- Límite conocido: el número de documento no es secreto; eleva la barrera pero no equivale a verificar el correo.

### Infraestructura

Persistencia:
- `PacienteEntity` (tabla `pacientes`): columnas de los campos del dominio; `@ManyToOne(optional = false, fetch = LAZY) @JoinColumn(name = "eps_id")` a `EpsEntity`; `@OneToOne(fetch = LAZY) @JoinColumn(name = "usuario_id", unique = true)` a `UsuarioEntity`; enums como `STRING`.
- La unicidad de documento y correo se valida en el servicio (solo entre activos, para permitir re-registro tras borrado lógico); no se crean índices únicos en BD.
- `PacienteJpaRepository` con métodos derivados; `PacientePersistenceAdapter` resuelve relaciones con `getReferenceById` y mapea ids al dominio.
- `UsuarioJpaRepository`: se agrega `findByEmailIgnoreCase`.

REST — `PacienteController` en `/api/v1/pacientes`:

| Método | Ruta | Rol | Respuesta |
|---|---|---|---|
| POST | `/` | RECEPCIONISTA, ADMIN | 201 + paciente |
| GET | `/` | RECEPCIONISTA, ADMIN | lista de activos; con `?tipoDocumento=&numeroDocumento=` devuelve lista con 0 o 1 |
| GET | `/{id}` | RECEPCIONISTA, ADMIN | paciente |
| GET | `/me` | PACIENTE | su ficha |
| PUT | `/{id}` | RECEPCIONISTA, ADMIN | paciente |
| PATCH | `/{id}/estado-afiliacion` | RECEPCIONISTA, ADMIN | paciente |
| DELETE | `/{id}` | RECEPCIONISTA, ADMIN | 204 |

DTOs: `PacienteRequest` (validaciones: `@NotNull` tipo, `@NotBlank` número/nombres/apellidos, `@Past` fecha, `@Email` correo opcional, `@NotNull` epsId), `EstadoAfiliacionRequest` (`@NotNull` estado), `PacienteResponse` (todos los campos + `tieneUsuario` booleano, sin exponer el id de usuario). `PacienteMapper` estático como `EpsMapper`. Anotaciones OpenAPI como en `EpsController`.

### Cambio adyacente incluido

`EpsController` `PUT /{id}` y `DELETE /{id}` no tienen `@PreAuthorize`: cualquier usuario autenticado puede editar o desactivar EPS. Se agrega `@PreAuthorize("hasRole('ADMIN')")` en un commit aparte.

### Pruebas

- `PacienteServiceTest`: crear OK con y sin usuario existente, EPS inexistente/inactiva, documento duplicado, correo duplicado, actualizar con cambio de correo vinculado rechazado, cambiar estado, eliminar, mi ficha sin paciente.
- `UsuarioServiceTest`: registro vincula paciente existente; registro sin paciente no toca pacientes.
- `PacienteControllerTest` (`@WebMvcTest`, mismo estilo que `EpsControllerTest`): códigos 201/200/204/400.
- `PacientePersistenceAdapterTest`, `PacienteMapperTest`.
- La suite completa (`mvnw test`) debe quedar en verde.

### Documentación

README: mover "Módulo de Pacientes" a módulos implementados, documentar endpoints y el paso de asignar rol `RECEPCIONISTA` en Supabase.

## Decisiones tomadas por el implementador (delegadas)

El usuario delegó estas decisiones: lista de campos, `RC` como tipo de documento, 422 para duplicados, `GET /me` para el paciente, tipo de documento modificable (número no, decisión del usuario), correo de login del usuario independiente del correo del paciente, unicidad solo entre activos validada en servicio, sin caché, inclusión del arreglo de `@PreAuthorize` en EPS.

## Queda al implementador

Nombres exactos de métodos JPA derivados, mensajes de error, organización interna de los tests.

# Módulo de Médicos — Diseño

Fecha: 2026-11-29. Decisiones tomadas por el implementador (el usuario delegó todas).

## Intención

Registrar a los profesionales de la IPS con sus especialidades y tarjeta profesional. Es la base de Citas (qué médico atiende, en qué especialidad) y de Historia Clínica (exclusiva del rol `MEDICO`, así que el médico necesita cuenta para iniciar sesión).

## Objetivos

- Catálogo de especialidades administrado por `ADMIN`.
- CRUD de médicos por `ADMIN`, con borrado lógico, siguiendo el patrón hexagonal de EPS y Pacientes.
- Asignar el rol `MEDICO` de forma explícita y quitarlo al desactivar.
- Cualquier usuario autenticado puede listar médicos (por especialidad) y especialidades: Citas lo necesitará.
- El médico consulta su propio perfil en `GET /api/v1/medicos/me`.

## No objetivos

Horarios y disponibilidad (van con Citas), paginación, caché, historial, edición del perfil por el propio médico, una cuenta con varios roles a la vez.

## Anti-objetivos

- Que una cuenta reciba el rol `MEDICO` sin acción explícita de un `ADMIN`.
- Que un médico desactivado conserve privilegios de `MEDICO`.
- Médicos duplicados por documento o tarjeta profesional.

## Enfoques considerados

| Enfoque | Pros | Contras |
|---|---|---|
| **A (elegido)** El médico se registra como usuario normal; el `ADMIN` crea el perfil indicando el correo de esa cuenta y el sistema cambia el rol a `MEDICO` | Nadie maneja contraseñas ajenas; elevación de rol explícita | El médico debe registrarse antes |
| B El `ADMIN` crea cuenta + perfil con contraseña temporal | Un solo paso | Entrega y cambio obligatorio de contraseña, más superficie de seguridad |
| C Vínculo automático por correo como en Pacientes | Cómodo | Cualquiera que se registre con el correo de un médico obtendría el rol `MEDICO` |

## Diseño

### Dominio
- `Especialidad` record: `id`, `nombre` (recortado), `activo`.
- `Medico` record: `id`, `tipoDocumento`, `numeroDocumento`, `nombres`, `apellidos`, `tarjetaProfesional`, `telefono`, `usuarioId`, `especialidadIds` (`Set<Long>`, copia inmutable), `activo`. Recorta textos; `desactivado()`.
- `Usuario.conRol(Role)`.

### Reglas (`MedicoService`, `@Transactional` en escrituras)
- **Crear:** la cuenta indicada por correo debe existir, estar activa y tener rol `PACIENTE` (no se degradan `ADMIN`/`RECEPCIONISTA` ni se reasigna un `MEDICO`); si no, 422. La cuenta no puede tener ya un perfil de médico activo (422). Si la cuenta tiene una ficha de paciente activa, 422 (una cuenta tiene un solo rol; al pasar a `MEDICO` perdería `/pacientes/me`). Documento (tipo + número) y tarjeta profesional únicos entre médicos activos (422). Al menos una especialidad; todas deben existir y estar activas (422). Guarda el médico, cambia el rol de la cuenta a `MEDICO`, publica evento `MEDICO`.
- **Actualizar:** número de documento y cuenta inmutables (422 si cambia el número); tipo de documento, nombres, apellidos, tarjeta, teléfono y especialidades editables con las mismas validaciones de unicidad excluyendo su propio id.
- **Eliminar:** borrado lógico y la cuenta vuelve a rol `PACIENTE`.
- **Consultas:** solo médicos activos; `listar(especialidadId opcional)`; `obtenerPorEmailUsuario` para `/me` (404 si no hay perfil activo).

`EspecialidadService`: crear (nombre único entre activas, sin distinguir mayúsculas), listar activas, obtener, actualizar, eliminar (borrado lógico; 422 si algún médico activo la tiene, para no dejar médicos con especialidades inactivas).

### Persistencia
- `especialidades` (`nombre`, `activo`).
- `medicos`: columnas del dominio, `@ManyToOne(optional=false) usuario_id` **sin restricción única** (un médico desactivado conserva su fila; "un perfil activo por cuenta" se valida en servicio, así la cuenta puede volver a ser médico), `@ManyToMany` a especialidades con tabla `medico_especialidades`.
- Unicidades validadas en servicio (solo entre activos), igual que Pacientes.
- Puerto `UsuarioRepositoryPort.guardar` existente para cambiar el rol; `PacienteRepositoryPort.buscarActivoPorUsuarioId` para el chequeo de ficha.

### REST
| Método | Ruta | Rol |
|---|---|---|
| POST/PUT/DELETE | `/api/v1/especialidades[/{id}]` | ADMIN |
| GET | `/api/v1/especialidades[/{id}]` | autenticado |
| POST | `/api/v1/medicos` (body con `emailUsuario`) | ADMIN |
| GET | `/api/v1/medicos?especialidadId=` | autenticado |
| GET | `/api/v1/medicos/{id}` | autenticado |
| GET | `/api/v1/medicos/me` | MEDICO |
| PUT/DELETE | `/api/v1/medicos/{id}` | ADMIN |

`MedicoResponse` incluye especialidades como `{id, nombre}` y no expone correo ni id de usuario (lo ven pacientes). Evento RabbitMQ `datamed.medico.registrado`.

### Lecciones aplicadas de Pacientes
Textos recortados en dominio, correo comparado sin mayúsculas, rol leído de BD en cada request (el cambio a `MEDICO` aplica de inmediato sin nuevo token).

## Pruebas
Servicio (todas las reglas), controller (`@WebMvcTest` + reflexión de roles), adaptador, mapper, dominio. Suite completa en verde.

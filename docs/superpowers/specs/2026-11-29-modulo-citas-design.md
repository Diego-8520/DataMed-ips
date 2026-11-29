# Módulo de Citas — Diseño

Fecha: 2026-11-29. Decisiones tomadas por el implementador (el usuario delegó todas).

## Intención

Agendar, reasignar, cancelar y marcar como atendidas las citas entre pacientes y médicos, validando horario de atención, disponibilidad y convenio EPS. Es la base de Historia Clínica (que partirá de una cita ATENDIDA).

## Objetivos

- Recepción (`RECEPCIONISTA`/`ADMIN`) agenda para cualquier paciente; el `PACIENTE` agenda para sí mismo.
- Validar: afiliación `ACTIVO` del paciente, EPS activa, médico activo con la especialidad pedida, horario de atención, fecha futura y que ni médico ni paciente tengan otra cita en ese bloque.
- Reasignar (otro médico de la misma especialidad y/u otro horario) y cancelar con motivo.
- El médico marca como ATENDIDA su propia cita una vez llegada la hora.
- Consultar disponibilidad (bloques libres de un médico en un día), agenda del día para recepción y "mis citas" para paciente y médico.

## No objetivos

Horarios distintos por médico, festivos, recordatorios/notificaciones, pagos/copagos, estado NO_ASISTIO, paginación, listas de espera.

## Anti-objetivos

- Doble reserva del mismo bloque para un médico o un paciente, incluso con dos peticiones simultáneas.
- Agendar a un paciente en MORA/INACTIVO o con EPS desactivada.
- Que un paciente vea, cancele o mueva citas de otro.

## Enfoques considerados

| Enfoque | Pros | Contras |
|---|---|---|
| **A (elegido)** Horario global configurable (días, hora inicio/fin, duración de bloque) + bloques fijos | Simple, suficiente para la entrega, la disponibilidad se calcula sin tablas extra | Todos los médicos atienden en el mismo horario |
| B Agenda semanal por médico (tabla de franjas) | Realista | Módulo de horarios completo; más superficie y pruebas |
| C Citas de duración libre con solapamiento por rangos | Flexible | Validar solapes y garantizar unicidad en BD es mucho más difícil |

### Garantía contra doble reserva
Un índice único simple `(medico_id, fecha_hora)` chocaría con citas CANCELADAS (lección de Pacientes/Médicos). Se usan columnas `bloque_medico` y `bloque_paciente` que valen `fecha_hora` cuando la cita ocupa el bloque (PROGRAMADA o ATENDIDA) y `NULL` cuando está CANCELADA, con restricciones únicas `(medico_id, bloque_medico)` y `(paciente_id, bloque_paciente)`. Postgres permite varios `NULL`, así que las canceladas no estorban y `ddl-auto` puede crear las restricciones. El servicio valida antes (422 con mensaje claro); si dos peticiones compiten, la BD rechaza la segunda y `GlobalExceptionHandler` responde **409**.

## Diseño

### Configuración (`application.yaml`, prefijo `app.citas`)
`zona: America/Bogota`, `duracion-minutos: 30`, `hora-inicio: "07:00"`, `hora-fin: "17:00"` (último bloque inicia 16:30), `dias: MONDAY..FRIDAY`, `horas-minimas-cambio-paciente: 2`. Un `Clock` en esa zona se inyecta para poder probar "ahora".

### Dominio
- `EstadoCita`: `PROGRAMADA`, `ATENDIDA`, `CANCELADA`.
- `Cita` record: `id, pacienteId, medicoId, especialidadId, fechaHora (LocalDateTime), estado, motivoCancelacion`; `cancelar(motivo)`, `atender()`, `reprogramar(medicoId, fechaHora)`, `ocupaBloque()`.
- `HorarioAtencion` record: valida un `LocalDateTime` (día hábil, dentro de jornada, alineado al bloque, segundos 0) y genera los bloques de una fecha.
- `AccesoDenegadoException` → 403.
- `Actor(String email, Role rol)` en `application.model`: quién hace la petición, resuelto por el controller desde las autoridades reales.

### Reglas (`CitaService`, escrituras `@Transactional`)
- **Crear** (`crear(pacienteId, …)` para personal; `crearParaMi(email, …)` para paciente): paciente activo; afiliación `ACTIVO`; su EPS activa; médico activo que tenga la especialidad; fecha futura y válida en el horario; médico y paciente libres en el bloque. Guarda PROGRAMADA y publica evento `CITA` (`datamed.cita.registrada`).
- **Reasignar** (`medicoId` opcional = mismo médico, `fechaHora` obligatoria): solo PROGRAMADA; personal siempre; el paciente solo la suya y con al menos 2 h de anticipación respecto a la hora actual de la cita; la especialidad no cambia; mismas validaciones excluyendo la propia cita.
- **Cancelar** (`motivo` obligatorio): solo PROGRAMADA; personal siempre; paciente solo la suya con 2 h de anticipación; médico no cancela (403).
- **Atender**: solo el médico dueño; PROGRAMADA; `fechaHora <= ahora`.
- **Consultas:** `agendaDelDia(fecha, medicoId?, pacienteId?)` para personal; `misCitas(actor)` para paciente (todas, recientes primero) o médico (opcional `fecha`); `obtener(id, actor)` para personal o dueño (403 si no); `disponibilidad(medicoId, fecha)` bloques libres futuros.

Errores: referencias del cuerpo inexistentes o inválidas → 422; `{id}` de ruta inexistente → 404; sin permiso sobre la cita → 403; carrera de doble reserva → 409.

### Persistencia
`citas`: `paciente_id`, `medico_id`, `especialidad_id` (`@ManyToOne` LAZY, solo se leen ids), `fecha_hora`, `estado`, `motivo_cancelacion`, `bloque_medico`, `bloque_paciente` + dos `@UniqueConstraint`.

### REST `/api/v1/citas`
| Método | Ruta | Rol |
|---|---|---|
| POST | `/` (body con `pacienteId`) | RECEPCIONISTA, ADMIN |
| POST | `/mias` | PACIENTE |
| GET | `/?fecha=&medicoId=&pacienteId=` | RECEPCIONISTA, ADMIN |
| GET | `/mias?fecha=` | PACIENTE, MEDICO |
| GET | `/disponibilidad?medicoId=&fecha=` | autenticado |
| GET | `/{id}` | personal o dueño |
| PATCH | `/{id}/reasignar` | RECEPCIONISTA, ADMIN, PACIENTE (dueño) |
| PATCH | `/{id}/cancelar` | RECEPCIONISTA, ADMIN, PACIENTE (dueño) |
| PATCH | `/{id}/atender` | MEDICO (dueño) |

## Pruebas
Dominio (`HorarioAtencion`, `Cita`), servicio con `Clock` fijo (todas las reglas y permisos), adaptador, mapper, controller con autoridades reales, manejador 403/409, mapeo de restricciones únicas por reflexión.

## Ajustes tras la revisión final
- Reasignar, cancelar y atender leen la cita con bloqueo de fila (`PESSIMISTIC_WRITE`), así dos cambios simultáneos no se pisan: el segundo espera y ve el estado ya actualizado.
- No se puede desactivar un médico ni un paciente con citas PROGRAMADAS (422): primero se reasignan o cancelan.
- El 409 distingue la doble reserva (`uk_cita_bloque_*`) del resto de conflictos de integridad, que reciben un mensaje neutro. El motivo de cancelación admite máximo 255 caracteres (400).
- `HorarioAtencion.bloques` ya no ofrece un bloque que cruce la medianoche.

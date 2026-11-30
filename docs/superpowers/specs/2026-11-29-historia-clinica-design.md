# Módulo de Historia Clínica — Diseño

Fecha: 2026-11-29. Decisiones tomadas por el implementador (el usuario delegó todas).

## Intención

Registrar el acto médico (motivo de consulta, examen, diagnóstico, tratamiento) de cada cita atendida, exclusivo del rol `MEDICO`, y permitir consultar la historia clínica de un paciente con la confidencialidad que exige un dato de salud.

## Objetivos

- El médico asignado registra la atención de su cita cuando ya llegó la hora; la cita pasa a `ATENDIDA` en la misma operación.
- Un registro por cita. Los registros **no se editan ni se borran**: las correcciones se hacen con **notas aclaratorias** fechadas del mismo médico autor (práctica de la normativa colombiana de historia clínica, Res. 1995/1999).
- Consultar la historia de un paciente (registros más recientes primero, con sus notas).
- Base para el módulo futuro de Incapacidades y Órdenes (CIE-10).

## No objetivos

Signos vitales estructurados, catálogo CIE-10 completo, adjuntos/imágenes, firma digital, auditoría de lecturas, exportar a PDF, eventos RabbitMQ (no se publican datos clínicos en mensajes).

## Anti-objetivos

- Que recepción o administración lean contenido clínico.
- Que un médico lea la historia de un paciente al que nunca ha atendido ni tiene agendado.
- Que un registro clínico se modifique o desaparezca.
- Dos registros para la misma cita.

## Enfoques considerados

| Enfoque | Pros | Contras |
|---|---|---|
| **A (elegido)** Registro inmutable por cita + notas aclaratorias en tabla aparte | Cumple la práctica legal, trazable, simple | Corregir requiere una nota, no se reescribe |
| B Registro editable con historial de versiones | Cómodo para el médico | Más complejo; edición directa no es aceptable en historia clínica |
| C Registro editable sin historial | Muy simple | Pierde trazabilidad: inaceptable |

## Diseño

### Dominio
- `RegistroClinico` record: `id, citaId, pacienteId, medicoId, fechaAtencion (fecha/hora de la cita), motivoConsulta, examenFisico?, diagnostico, codigoCie10?, tratamiento, observaciones?, creadoEn, notas (List<NotaAclaratoria>, copia inmutable)`. Recorta textos; CIE-10 en mayúsculas y validado: acepta el formato con punto (`A00`, `A00.0`, `A00.00`) y el de 4 caracteres de las tablas RIPS/SISPRO (`A099`, `I10X`), guardado tal como se escribe.
- `NotaAclaratoria` record: `id, medicoId, contenido, creadoEn`.

### Reglas (`HistoriaClinicaService`)
- **Registrar** (`MEDICO`): la cita existe (404), es del médico autenticado (403), no está `CANCELADA` (422), ya llegó su hora (422), no tiene registro previo (422; carrera → 409 por restricción única). Si estaba `PROGRAMADA` se marca `ATENDIDA`. La cita se lee con bloqueo de fila. Se guarda `creadoEn = ahora`.
- **Historia de un paciente** (`MEDICO`): el paciente existe (404) y el médico tiene o tuvo una cita no cancelada con él (si no, 403).
- **Mi historia** (`PACIENTE`): la de su ficha.
- **Obtener registro:** el paciente dueño o un médico con relación de atención con ese paciente; si no, 403.
- **Nota aclaratoria:** solo el médico autor del registro; contenido obligatorio.
- `ADMIN` y `RECEPCIONISTA` no tienen acceso a contenido clínico.

### Persistencia
- `registros_clinicos`: `cita_id` único (no hay borrado lógico, así que el índice único no choca), `paciente_id`, `medico_id`, `fecha_atencion`, textos como `text`, `codigo_cie10`, `creado_en`.
- `notas_aclaratorias`: `registro_id`, `medico_id`, `contenido text`, `creado_en`.
- `CitaRepositoryPort.existeRelacionMedicoPaciente(medicoId, pacienteId)`: alguna cita `PROGRAMADA` o `ATENDIDA` entre ellos.

### REST `/api/v1/historia-clinica`
| Método | Ruta | Rol |
|---|---|---|
| POST | `/citas/{citaId}` | MEDICO (asignado) |
| GET | `/pacientes/{pacienteId}` | MEDICO (con relación) |
| GET | `/mia` | PACIENTE |
| GET | `/{id}` | paciente dueño o médico con relación |
| POST | `/{id}/notas` | MEDICO autor |

Límites de tamaño en el cuerpo (400): motivo, diagnóstico y tratamiento hasta 2000 caracteres; examen y observaciones hasta 4000; nota hasta 2000.

## Pruebas
Dominio, servicio con reloj fijo (todas las reglas y permisos), adaptador, mapper, controller con autoridades reales, mapeo de restricción única. E2E contra la app local al final.

## Ajustes y decisiones tras la revisión final
- El CIE-10 acepta también el formato RIPS de 4 caracteres (`I10X`, `K359`), el que usan las tablas oficiales en Colombia.
- Inmutabilidad reforzada en persistencia: las entidades son `@Immutable` (Hibernate ignora actualizaciones) y el adaptador rechaza guardar un registro con id existente.
- **Decisión (no se cambia):** un paciente desactivado no puede consultar `/historia-clinica/mia`. Desactivar una ficha libera su vínculo con la cuenta (corrección del módulo de Pacientes para permitir re-registro), así que la cuenta ya no se asocia a esa historia. El paciente puede solicitar copia en la IPS y los médicos con relación siguen viéndola. Rehacer esto exigiría rediseñar el vínculo cuenta–ficha.
- Pendientes menores conocidos: un médico sin relación distingue con 404/403 si un id existe (solo ids, sin contenido); `PATCH /citas/{id}/atender` puede cerrar una cita sin registro clínico; los registros pueden hacerse tiempo después de la cita (queda `creadoEn` como traza); sin índices explícitos en las nuevas claves foráneas.

# DataMed IPS - API RESTful de Gestión Clínica

DataMed IPS es el backend centralizado para un sistema de gestión de centros médicos o IPS (Institución Prestadora de Servicios de Salud). Permite administrar el ciclo de vida del paciente, la verificación de convenios EPS, la autenticación basada en JWT, la caché con Redis, tareas programadas y mensajería asíncrona con RabbitMQ y el mantenimiento de registros con política de borrado lógico.

---

## Estado Actual y Cobertura del Proyecto

### Módulos Implementados (Funcionales)

- **Autenticación y Seguridad (`Auth`):**
  - Registro de usuarios con contraseña encriptada (BCrypt).
  - Asignación de roles por defecto (`PACIENTE`).
  - Login y generación/validación de tokens **JWT Bearer**.
  - Control de acceso por roles (`ADMIN`, `RECEPCIONISTA`, `MEDICO`, `PACIENTE`).
- **Gestión de Convenios EPS (`EPS`):**
  - Creación, actualización y desactivación de EPS (restringido a rol `ADMIN`).
  - Consulta de catálogo optimizada mediante caché con **Redis**.
  - **Borrado Lógico (Soft Delete):** Desactivación mediante `activo = false` para preservar la integridad de datos.
- **Gestión de Pacientes (`Pacientes`):**
  - Registro en ventanilla por `RECEPCIONISTA` o `ADMIN`, con EPS activa obligatoria.
  - Documento (tipo + número) único entre pacientes activos. El **número de documento no se puede modificar**; el tipo sí (p. ej. RC → TI → CC).
  - Estado de afiliación (`ACTIVO`, `INACTIVO`, `MORA`) con endpoint propio.
  - Correo opcional y modificable. La ficha se vincula automáticamente a una cuenta solo si **coinciden el correo y el número de documento** (al registrar el paciente o cuando el paciente crea su cuenta). Así, conocer el correo de un paciente no basta para ver su ficha.
  - El rol `PACIENTE` consulta su propia ficha en `GET /api/v1/pacientes/me`.
  - Borrado lógico y evento RabbitMQ `datamed.paciente.registrado` al crear.
- **Gestión de Médicos y Especialidades (`Medicos`):**
  - Catálogo de especialidades administrado por `ADMIN`; una especialidad asignada a médicos activos no se puede desactivar.
  - El médico se registra como usuario normal y el `ADMIN` crea su perfil indicando el correo de esa cuenta: la cuenta pasa a rol `MEDICO` y vuelve a `PACIENTE` si el médico se desactiva. Nunca se asigna el rol `MEDICO` de forma automática.
  - Documento y tarjeta profesional únicos entre médicos activos; el número de documento no se puede modificar. Al menos una especialidad activa.
  - Cualquier usuario autenticado lista médicos (filtro `?especialidadId=`); pacientes ven una vista pública sin documento ni teléfono.
  - El rol `MEDICO` consulta su perfil en `GET /api/v1/medicos/me`. Evento RabbitMQ `datamed.medico.registrado`.
- **Agendamiento de Citas (`Citas`):**
  - Horario de atención configurable (`app.citas.*`: días, hora inicio/fin, bloques de 30 min, zona `America/Bogota`).
  - Recepción agenda para cualquier paciente; el paciente agenda para sí. Se exige afiliación `ACTIVO`, EPS activa, médico activo con la especialidad, fecha futura dentro del horario y que médico y paciente estén libres en ese bloque.
  - Doble reserva bloqueada también en la base de datos (restricciones únicas que ignoran citas canceladas); una carrera responde `409`.
  - Reasignar (médico y/u horario, misma especialidad) y cancelar con motivo: personal siempre; el paciente solo sus citas y con al menos 2 h de anticipación (`app.citas.horas-minimas-cambio-paciente`).
  - El médico asignado marca la cita como `ATENDIDA` cuando llega la hora. Disponibilidad de bloques libres por médico y día.
  - Evento RabbitMQ `datamed.cita.registrada`. Sin permiso sobre una cita → `403`.
- **Historia Clínica (`HistoriaClinica`):**
  - El médico asignado registra el acto médico de su cita cuando llega la hora (motivo de consulta, examen físico, diagnóstico con código CIE-10 opcional, tratamiento, observaciones); la cita pasa a `ATENDIDA`. Un registro por cita.
  - Los registros **no se editan ni se borran**: las correcciones se hacen con **notas aclaratorias** fechadas del médico autor.
  - Confidencialidad: solo el paciente (su propia historia) y los médicos que lo tienen o tuvieron agendado ven el contenido clínico. `ADMIN` y `RECEPCIONISTA` no tienen acceso. No se publican datos clínicos en RabbitMQ.
- **Tareas Programadas (Jobs / CronServices):**
  - Job que genera el resumen de EPS activas a través del caso de uso `GenerarResumenEpsUseCase`.
  - Tres estrategias seleccionables por configuración: `cron` (por defecto, todos los días a las 6:00), `fixed-delay` y `fixed-rate`.
- **Mensajería Asíncrona con AMQP (RabbitMQ):**
  - Eventos de dominio publicados al registrar usuarios, EPS, pacientes, médicos y citas, consumidos de forma asíncrona.
- **Infraestructura y Documentación:**
  - Persistencia remota en **PostgreSQL (Supabase)** vía Session Pooler.
  - Caché distribuida en **Redis Cloud**.
  - Documentación interactiva con **OpenAPI 3 / Swagger UI** (soporte Bearer JWT).
  - Manejo global de excepciones (`GlobalExceptionHandler`).

### Mejoras Futuras

- **Incapacidades y Órdenes Médicas:** emisión de certificados (CIE-10) y órdenes médicas asociadas a la historia clínica. Queda fuera del alcance de esta entrega.

---

## Arquitectura Hexagonal (Ports and Adapters)

El proyecto está diseñado bajo los principios de Arquitectura Hexagonal, desacoplando el núcleo de dominio de los frameworks externos y bases de datos. Las dependencias apuntan siempre hacia el dominio: los servicios de aplicación solo conocen los puertos, y la infraestructura (REST, JPA, Redis, RabbitMQ, scheduler) los implementa o los invoca.

```text
src/main/java/com/clinica/medica/
├── domain/                         # Núcleo de dominio (sin dependencias de frameworks)
│   ├── model/                      # Entidades y value objects (Usuario, Eps, Paciente, Cita, etc.)
│   └── exceptions/                 # Excepciones de reglas de negocio
├── application/                    # Capa de aplicación
│   ├── model/                      # Modelos de aplicación (eventos, resúmenes, actor)
│   ├── ports/
│   │   ├── input/                  # Casos de uso (interfaces *UseCase)
│   │   └── output/                 # Puertos de salida (repositorios, publicación de eventos)
│   └── services/                   # Implementación de los casos de uso
└── infrastructure/                 # Adaptadores
    ├── adapters/
    │   ├── input/
    │   │   ├── rest/               # Controladores REST, DTOs y mappers
    │   │   ├── messaging/          # Consumidor RabbitMQ (@RabbitListener)
    │   │   └── scheduling/         # Jobs programados (@Scheduled: cron, fixedDelay, fixedRate)
    │   └── output/
    │       ├── persistence/        # Adaptadores JPA / PostgreSQL y caché Redis
    │       │   └── entities/       # Entidades JPA
    │       └── messaging/          # Productor RabbitMQ (RabbitTemplate)
    ├── security/                   # Spring Security, filtro JWT, UserDetailsService
    ├── config/                     # Arranque, OpenAPI, Redis, RabbitMQ, scheduling
    └── exceptions/                 # GlobalExceptionHandler
```

---

## Características Principales

1. **Autenticación Stateless con JWT:** Spring Security con firma y validación de tokens JWT; autorización por rol con `@PreAuthorize`.
2. **Persistencia en PostgreSQL (Supabase):** conexión remota por Session Pooler con SSL obligatorio; configurable por variables de entorno.
3. **Caché con Redis:** el catálogo de EPS (`GET /api/v1/eps`) se cachea en el adaptador de persistencia (`@Cacheable`) y se invalida en cada escritura (`@CacheEvict`). TTL configurable con `REDIS_TTL_MS`.
4. **Jobs programados:** ver [Tareas Programadas](#tareas-programadas-jobs-y-cronservices).
5. **Colas AMQP con RabbitMQ:** ver [Mensajería con RabbitMQ](#mensajería-con-rabbitmq-amqp).
6. **Borrado Lógico (Soft Delete):** ninguna entidad se elimina físicamente (`activo = false`).
7. **Documentación OpenAPI 3 / Swagger UI:** interfaz interactiva con autenticación Bearer JWT.
8. **Manejo Global de Excepciones:** respuestas con códigos HTTP semánticos (400, 401, 403, 404, 409).

---

## Tareas Programadas (Jobs y CronServices)

El adaptador de entrada `infrastructure/adapters/input/scheduling` dispara el caso de uso `GenerarResumenEpsUseCase`, que cuenta las EPS activas y registra el resumen en el log. La estrategia se elige con una variable de entorno y solo se activa una a la vez:

| Modo (`MEDIAMED_IPS_SCHEDULER_MODE`) | Clase | Parámetro |
|---|---|---|
| `cron` (por defecto) | `ReporteEpsSchedulerAdapter` | `MEDIAMED_IPS_CRON` (por defecto `0 0 6 * * *`, todos los días a las 6:00) |
| `fixed-delay` | `ReporteEpsFixedDelaySchedulerAdapter` | `MEDIAMED_IPS_FIXED_DELAY_MS` (por defecto 60000) |
| `fixed-rate` | `ReporteEpsFixedRateSchedulerAdapter` | `MEDIAMED_IPS_FIXED_RATE_MS` (por defecto 60000) |

Para verlo funcionar sin esperar al día siguiente, use por ejemplo `MEDIAMED_IPS_CRON="0 * * * * *"` (cada minuto).

---

## Mensajería con RabbitMQ (AMQP)

- **Exchange:** `datamed.eventos` (tipo *topic*, durable).
- **Cola:** `datamed.registros.queue` (durable), enlazada con las *routing keys* `datamed.usuario.registrado`, `datamed.eps.registrada`, `datamed.paciente.registrado`, `datamed.medico.registrado` y `datamed.cita.registrada`.
- **Productor:** los servicios publican un `RegistroCreadoEvento` mediante el puerto de salida `EventoRegistroPuerto`, implementado por `RabbitMqEventoRegistroAdapter` (`RabbitTemplate`, mensajes JSON).
- **Consumidor:** `RabbitMqEventoRegistroListener` (`@RabbitListener`) recibe los eventos y los delega al caso de uso `ProcesarEventoRegistroUseCase`.
- Por confidencialidad, **no se publican datos clínicos** en la cola.

La consola de administración de RabbitMQ queda en `http://localhost:15672` (usuario `guest`, contraseña `guest`) al usar `docker-compose.yml`.

---

## Tecnologías Utilizadas

- **Lenguaje:** Java 17
- **Framework Principal:** Spring Boot 4
- **Seguridad:** Spring Security, JWT (jjwt)
- **Persistencia:** Spring Data JPA, Hibernate, PostgreSQL
- **Caché:** Redis (spring-boot-starter-data-redis, spring-boot-starter-cache)
- **Mensajería:** RabbitMQ (spring-boot-starter-amqp)
- **Documentación:** SpringDoc OpenAPI 3 (swagger-ui)
- **Pruebas:** JUnit 5, Mockito, Spring MockMvc, JaCoCo (cobertura mínima de líneas del 80 %)
- **Utilidades:** Lombok, MapStruct

---

## Guía de Ejecución Local

### Prerrequisitos

- Java 17 o superior.
- Acceso a Supabase y Redis Cloud (las contraseñas se pasan por variables de entorno).
- RabbitMQ en `localhost:5672` (por ejemplo con Docker, ver paso 2).
- Git.

### 1. Clonar el repositorio

```bash
git clone https://github.com/Diego-8520/DataMed-ips.git
cd DataMed-ips
```

### 2. Levantar RabbitMQ

```bash
docker compose up -d rabbitmq
```

Por defecto la aplicación usa Supabase (PostgreSQL) y Redis Cloud, y RabbitMQ en `localhost`.

**Opcional, todo local:** `docker compose up -d` también levanta PostgreSQL (`localhost:5432`, base/usuario/contraseña `datamed`) y Redis (`localhost:6379`). Para usarlos, define `DB_URL=jdbc:postgresql://localhost:5432/datamed`, `DB_USER=datamed`, `DB_PASSWORD=datamed`, `REDIS_HOST=localhost`, `REDIS_PORT=6379`, `REDIS_USER=` y `REDIS_PASSWORD=`.

### 3. Configurar variables de entorno

`JWT_SECRET` es obligatoria (mínimo 32 caracteres): sin ella la aplicación no arranca. Las contraseñas (`DB_PASSWORD`, `REDIS_PASSWORD`) nunca se guardan en el repositorio.

| Variable | Por defecto | Uso |
|---|---|---|
| `JWT_SECRET` | *(ninguno, obligatoria)* | Clave de firma de los JWT |
| `JWT_EXPIRATION_MS` | `86400000` | Vigencia del token (24 h) |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | Supabase (contraseña sin valor real) | Base de datos |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_USER` / `REDIS_PASSWORD` | Redis Cloud (contraseña sin valor real) | Caché |
| `REDIS_TTL_MS` | `900000` | Vigencia de la caché (15 min) |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` / `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | `localhost` / `5672` / `guest` / `guest` | Broker AMQP |
| `MEDIAMED_IPS_SCHEDULER_MODE` / `MEDIAMED_IPS_CRON` | `cron` / `0 0 6 * * *` | Tareas programadas |

### 4. Ejecutar

En PowerShell, copia la plantilla `run.example.ps1` como `run.ps1` (está en `.gitignore`), ajusta los valores y ejecútala:

```powershell
Copy-Item run.example.ps1 run.ps1
.\run.ps1
```

En Bash:

```bash
JWT_SECRET="una-clave-larga-y-aleatoria-de-al-menos-32-caracteres" ./mvnw spring-boot:run
```

### 5. Ejecutar las pruebas

```bash
./mvnw verify
```

Ejecuta las pruebas unitarias y verifica con JaCoCo una cobertura mínima de líneas del 80 % (reporte en `target/site/jacoco/index.html`). Las pruebas no requieren base de datos, Redis ni RabbitMQ.

---

## Documentación y Pruebas con Swagger UI

Una vez iniciado el servidor, accede a la interfaz gráfica interactiva en tu navegador abriendo la URL de Swagger UI en localhost (`http://localhost:8080/swagger-ui.html`).

### Flujo de Pruebas Recomendado

1. **Registro de Usuario (`POST /api/v1/auth/register`):** Provee correo y contraseña para crear la cuenta inicial.
2. **Promoción a ADMIN:** En la base de datos, tabla `usuarios`, cambia la columna `rol` a `ADMIN` (por ejemplo `UPDATE usuarios SET rol = 'ADMIN' WHERE email = '...';`).
3. **Obtener JWT Token (`POST /api/v1/auth/login`):** Inicia sesión y copia la cadena token devuelta en la respuesta.
4. **Autorizar Swagger UI:** Haz clic en el botón verde **Authorize**, pega el token JWT y confirma.
5. **Probar Endpoints Protegidos:**
   - **Crear EPS (`POST /api/v1/eps`):** Registra una nueva Entidad Promotora de Salud (Requiere rol `ADMIN`).
   - **Consultar EPS (`GET /api/v1/eps`):** Consulta el catálogo (Servido mediante Redis Cache).
   - **Borrado Lógico (`DELETE /api/v1/eps/{id}`):** Marca la EPS como inactiva (`activo = false`).
6. **Promoción a RECEPCIONISTA:** En la base de datos, tabla `usuarios`, cambia la columna `rol` a `RECEPCIONISTA` y vuelve a iniciar sesión para obtener un token con ese rol.
7. **Probar Pacientes (`/api/v1/pacientes`, rol `RECEPCIONISTA` o `ADMIN`):**
   - **Registrar (`POST /api/v1/pacientes`):**
     ```json
     {
       "tipoDocumento": "CC",
       "numeroDocumento": "1020304050",
       "nombres": "Ana",
       "apellidos": "Pérez",
       "fechaNacimiento": "1990-05-10",
       "telefono": "3001234567",
       "direccion": "Calle 1 # 2-3",
       "email": "ana@correo.com",
       "epsId": 1
     }
     ```
   - **Listar / buscar (`GET /api/v1/pacientes?tipoDocumento=CC&numeroDocumento=1020304050`):** sin parámetros lista los activos; los dos parámetros van juntos.
   - **Consultar (`GET /api/v1/pacientes/{id}`)** y **actualizar (`PUT /api/v1/pacientes/{id}`)**.
   - **Cambiar afiliación (`PATCH /api/v1/pacientes/{id}/estado-afiliacion`):** `{"estadoAfiliacion": "MORA"}`.
   - **Desactivar (`DELETE /api/v1/pacientes/{id}`).**
8. **Ficha propia (`GET /api/v1/pacientes/me`, rol `PACIENTE`):** regístrate en `/api/v1/auth/register` con el mismo correo y número de documento del paciente; la ficha queda vinculada y se consulta con ese token:
   ```json
   {"email": "ana@correo.com", "password": "secreto", "numeroDocumento": "1020304050"}
   ```
   Si el documento no coincide, la cuenta se crea igual pero sin ficha vinculada.
9. **Especialidades (`/api/v1/especialidades`, escritura con rol `ADMIN`):** `POST {"nombre": "Pediatría"}`; `GET` disponible para cualquier usuario autenticado.
10. **Médicos (`/api/v1/medicos`):**
    - El médico crea su cuenta en `/api/v1/auth/register` (sin ficha de paciente asociada).
    - Un `ADMIN` registra el perfil (`POST /api/v1/medicos`):
      ```json
      {
        "tipoDocumento": "CC",
        "numeroDocumento": "79123456",
        "nombres": "Luis",
        "apellidos": "Gómez",
        "tarjetaProfesional": "TP-12345",
        "telefono": "3109876543",
        "especialidadIds": [1],
        "emailUsuario": "luis@correo.com"
      }
      ```
    - La cuenta pasa a rol `MEDICO` de inmediato (el rol se lee en cada petición) y el médico consulta `GET /api/v1/medicos/me` con su token.
    - `GET /api/v1/medicos?especialidadId=1` lista médicos; `PUT`/`DELETE /api/v1/medicos/{id}` con rol `ADMIN`.
11. **Citas (`/api/v1/citas`):**
    - Ver bloques libres: `GET /api/v1/citas/disponibilidad?medicoId=1&fecha=2026-12-01`.
    - Recepción agenda (`POST /api/v1/citas`):
      ```json
      {"pacienteId": 1, "medicoId": 1, "especialidadId": 1, "fechaHora": "2026-12-01T10:00:00"}
      ```
    - El paciente agenda para sí (`POST /api/v1/citas/mias`, sin `pacienteId`) y consulta `GET /api/v1/citas/mias`.
    - Reasignar: `PATCH /api/v1/citas/{id}/reasignar` con `{"fechaHora": "...", "medicoId": 2}` (`medicoId` opcional).
    - Cancelar: `PATCH /api/v1/citas/{id}/cancelar` con `{"motivo": "..."}`.
    - El médico ve su agenda en `GET /api/v1/citas/mias?fecha=...` y marca `PATCH /api/v1/citas/{id}/atender`.
    - Agenda del día para recepción: `GET /api/v1/citas?fecha=2026-12-01&medicoId=1`.
12. **Historia clínica (`/api/v1/historia-clinica`):**
    - Cuando llega la hora de la cita, el médico asignado registra la atención (`POST /api/v1/historia-clinica/citas/{citaId}`); la cita queda `ATENDIDA`:
      ```json
      {"motivoConsulta": "Cefalea de 3 días", "examenFisico": "Sin hallazgos", "diagnostico": "Migraña sin aura",
       "codigoCie10": "G43.0", "tratamiento": "Acetaminofén 500 mg c/8h", "observaciones": "Control en 1 mes"}
      ```
    - Corregir o ampliar: `POST /api/v1/historia-clinica/{id}/notas` con `{"contenido": "..."}` (solo el médico autor).
    - El médico consulta `GET /api/v1/historia-clinica/pacientes/{pacienteId}`; el paciente, `GET /api/v1/historia-clinica/mia`.

---

## Equipo de Desarrollo

- Diego (@Diego-8520)
- Angie Muñoz (@angiemunoz960)

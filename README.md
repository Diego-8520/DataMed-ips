# DataMed IPS - API RESTful de Gestión Clínica

DataMed IPS es el backend centralizado para un sistema de gestión de centros médicos o IPS (Institución Prestadora de Servicios de Salud). Permite administrar el ciclo de vida del paciente, la verificación de convenios EPS, la autenticación basada en JWT, el caching con Redis Cloud y el mantenimiento de registros con política de borrado lógico.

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
  - Consulta de catálogo optimizada mediante caché con **Redis Cloud**.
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
- **Infraestructura y Documentación:**
  - Persistencia remota en **PostgreSQL (Supabase)** vía Session Pooler.
  - Documentación interactiva con **OpenAPI 3 / Swagger UI** (soporte Bearer JWT).
  - Manejo global de excepciones (`GlobalExceptionHandler`).

### Próximos Módulos / Roadmap (Pendiente)

- **Módulo de Incapacidades y Órdenes Médicas:** Emisión de certificados (CIE-10) y órdenes médicas asociadas a la historia clínica.

---

## Arquitectura Hexagonal (Ports and Adapters)

El proyecto está diseñado bajo los principios de Arquitectura Hexagonal, desacoplando el núcleo de dominio de los frameworks externos y bases de datos:

```text
src/main/java/com/clinica/medica/
├── domain/                         # Núcleo de Dominio (Puro, sin dependencias de frameworks)
│   ├── models/                     # Entidades del dominio (Usuario, Eps, Paciente, Cita, etc.)
│   └── exceptions/                 # Excepciones de reglas de negocio
├── application/                    # Capa de Aplicación
│   ├── ports/                      # Puertos de Entrada y Salida
│   │   ├── input/                  # Interfaces UseCase (Casos de uso)
│   │   └── output/                 # Interfaces Repository (Puertos de persistencia)
│   └── services/                   # Implementaciones de servicios y lógica de negocio
└── infrastructure/                 # Capa de Infraestructura (Adaptadores externos)
    ├── adapters/
    │   ├── input/rest/             # Controladores REST HTTP (Endpoints, DTOs, Mappers)
    │   └── output/persistence/     # Adaptadores y repositorios JPA / PostgreSQL
    │       └── entities/           # Entidades de la base de datos
    ├── security/                   # Spring Security, Filtros JWT, UserDetailsService
    ├── config/                     # Configuración de OpenAPI (Swagger) y Redis Cache
    └── exceptions/                 # Controlador global de excepciones (GlobalExceptionHandler)
```

---

## Características Principales

1. **Autenticación Stateless con JWT:** Seguridad basada en Spring Security y tokens JWT signing/validation.
2. **Persistencia Remota en PostgreSQL (Supabase):** Conexión IPv4 mediante Supabase Session Pooler (puerto 6543) con SSL obligatorio.
3. **Caché de Alto Rendimiento (Redis Cloud):** Caching de catálogos frecuentes (`GET /api/v1/eps`) reduciendo tiempos de latencia y carga en la base de datos.
4. **Borrado Lógico (Soft Delete):** Mantenimiento de integridad de datos garantizando que ninguna entidad sea eliminada físicamente (`activo = false`).
5. **Documentación OpenAPI 3 / Swagger UI:** Interfaz interactiva para probar endpoints protegidos con autenticación Bearer JWT.
6. **Manejo Global de Excepciones:** Respuestas estandarizadas con códigos de estado HTTP semánticos (400, 401, 403, 404, 409).

---

## Tecnologías Utilizadas

- **Lenguaje:** Java 17
- **Framework Principal:** Spring Boot 3
- **Seguridad:** Spring Security, JWT (jjwt)
- **Persistencia:** Spring Data JPA, Hibernate, Driver PostgreSQL
- **Base de Datos Remota:** PostgreSQL en Supabase (Session Pooler)
- **Caché Remota:** Redis Cloud (spring-boot-starter-data-redis)
- **Documentación:** SpringDoc OpenAPI 3 (swagger-ui)
- **Utilidades:** Lombok

---

## Guía de Ejecución Local

### Prerrequisitos

- Java 17 o superior instalado.
- Git instalado.
- Terminal PowerShell o Bash.

### 1. Clonar el repositorio

Clona el repositorio desde GitHub e ingresa al directorio del proyecto:

```bash
git clone https://github.com/Diego-8520/DataMed-ips.git
cd DataMed-ips
```

### 2. Configurar Variables de Entorno

El proyecto utiliza externalización de configuraciones mediante variables de entorno para evitar almacenar credenciales sensibles en el repositorio.

Puedes iniciar la aplicación usando el script rápido de PowerShell `run.ps1`:

```powershell
.\run.ps1
```

O ejecutando:

```powershell
.\mvnw.cmd spring-boot:run
```

---

## Documentación y Pruebas con Swagger UI

Una vez iniciado el servidor, accede a la interfaz gráfica interactiva en tu navegador abriendo la URL de Swagger UI en localhost (`http://localhost:8080/swagger-ui.html`).

### Flujo de Pruebas Recomendado

1. **Registro de Usuario (`POST /api/v1/auth/register`):** Provee correo y contraseña para crear la cuenta inicial.
2. **Promoción a ADMIN:** En el panel web de Supabase, en la tabla usuario, modifica la columna rol a `ADMIN`.
3. **Obtener JWT Token (`POST /api/v1/auth/login`):** Inicia sesión y copia la cadena token devuelta en la respuesta.
4. **Autorizar Swagger UI:** Haz clic en el botón verde **Authorize**, pega el token JWT y confirma.
5. **Probar Endpoints Protegidos:**
   - **Crear EPS (`POST /api/v1/eps`):** Registra una nueva Entidad Promotora de Salud (Requiere rol `ADMIN`).
   - **Consultar EPS (`GET /api/v1/eps`):** Consulta el catálogo (Servido mediante Redis Cache).
   - **Borrado Lógico (`DELETE /api/v1/eps/{id}`):** Marca la EPS como inactiva (`activo = false`).
6. **Promoción a RECEPCIONISTA:** En Supabase, tabla `usuarios`, cambia la columna `rol` a `RECEPCIONISTA` y vuelve a iniciar sesión para obtener un token con ese rol.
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

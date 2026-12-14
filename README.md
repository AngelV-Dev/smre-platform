# SMRE Platform — Sistema de Monitoreo y Riesgo Estudiantil

Plataforma web para la gestión de tutorías, entrevistas de seguimiento y detección temprana de riesgo estudiantil (Spring Boot + React, arquitectura hexagonal).

## Primeros pasos

### 1. Configuración del entorno local
1. Copia el archivo de plantilla [`src/main/resources/application.properties.example`](src/main/resources/application.properties.example) a `src/main/resources/application.properties`.
2. Completa tus credenciales locales en `src/main/resources/application.properties` (base de datos MySQL `smre_db`, `jwt.secret` y credenciales de Google OAuth2 `client-id` / `client-secret`). Nunca subas `application.properties` al repositorio.
3. Levanta el backend con JDK 21 (`./mvnw spring-boot:run`) y el frontend (`cd frontend && npm install && npm run dev`).

### 2. Cuenta inicial
Al arrancar por primera vez, el sistema inicializa el catálogo de carreras, el periodo académico activo (`2026-II`) y la cuenta inicial:
- **Correo:** `ksalas@tecsup.edu.pe`
- **Rol:** `Admin y Tutor` (`ADMIN_TUTOR`, habilitada en el periodo activo)
- **Acceso:** Inicio de sesión con Google (`@tecsup.edu.pe`).

### 3. Orden de uso recomendado
1. **Matricular correos:** Registra en *Matrícula de Correos* los correos `@tecsup.edu.pe` autorizados para tutores y administradores.
2. **Registrar tutores y habilitarlos en el periodo:** Crea los tutores en *Registro de Tutores* y verifica que estén habilitados en el periodo activo.
3. **Revisar Duración Carreras:** Verifica la duración en ciclos y la cantidad de secciones por carrera en *Configuración de Carreras*.
4. **Cargar alumnos por CSV:** Importa el padrón de alumnos del periodo desde *Carga CSV*.
5. **Asignar clases a los tutores:** Asigna carreras, ciclos y secciones a cada tutor habilitado (y, de ser necesario, asigna alumnos especiales).
6. **Registrar entrevistas:** Los tutores evalúan a sus alumnos asignados y registran las entrevistas de seguimiento.
7. **Descargar el reporte general:** Desde *Reportes* (`/admin/reportes`), selecciona el periodo y descarga el consolidado institucional en Excel.

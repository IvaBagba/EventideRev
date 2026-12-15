# Eventide API

**El backend de Eventide: gestión de eventos, visibilidad por colectivos e inscripciones.**

Eventide nació como un proyecto de Desarrollo de Aplicaciones Multiplataforma (DAM) para centralizar la organización de actividades en entornos educativos. La API concentra las reglas de negocio y la persistencia, de modo que los distintos clientes puedan trabajar con un mismo modelo de datos.

[Aplicación multiplataforma](https://github.com/IvaBagba/Eventide_App)

`Java 17` · `Spring Boot 4.0.2` · `Spring Data JPA` · `PostgreSQL` · `Maven`

## Qué resuelve

- Administración de eventos con nombre, descripción, fecha, hora, ubicación, estado y colectivos destinatarios.
- Inicio de sesión mediante DNI y contraseña, verificada mediante BCrypt.
- Listado de eventos según el perfil del usuario, sus etiquetas y el estado de cada actividad.
- Creación, modificación y eliminación de eventos con comprobación del rol de administrador.
- Inscripción y baja de participantes; la inscripción comprueba la visibilidad, el estado y las inscripciones existentes.
- Consulta de los estados y etiquetas disponibles para construir formularios desde el cliente.

El núcleo funcional corresponde a una versión de prototipo académico. La autenticación y las comprobaciones de rol actuales son una primera implementación; el endurecimiento integral de seguridad y la preparación para producción forman parte del roadmap.

## Arquitectura

La aplicación sigue una estructura por capas. Spring MVC expone los endpoints REST; los servicios aplican las reglas del dominio; Spring Data JPA se encarga del acceso a PostgreSQL y los DTO delimitan el intercambio con el cliente.

```mermaid
flowchart LR
    A[Eventide App] -->|HTTP / JSON| B[Controllers]
    B --> C[Services]
    C --> D[Repositories]
    D --> E[(PostgreSQL)]
    C --> F[DTOs]
    F --> B
```

| Directorio | Responsabilidad |
| --- | --- |
| [Controllers](src/main/java/com/IvaBagba/EventideApi/Controllers) | API REST de autenticación, eventos y metadatos |
| [Services](src/main/java/com/IvaBagba/EventideApi/Services) | Login, visibilidad, permisos e inscripciones |
| [Models](src/main/java/com/IvaBagba/EventideApi/Models) | Entidades JPA y enumeraciones del dominio |
| [Repo](src/main/java/com/IvaBagba/EventideApi/Repo) | Repositorios de usuarios y eventos |
| [Dto](src/main/java/com/IvaBagba/EventideApi/Dto) | Contratos de entrada y respuesta |
| [Config](src/main/java/com/IvaBagba/EventideApi/Config) | Configuración de BCrypt, CORS e inicialización de datos |

### Modelo de dominio

```mermaid
erDiagram
    USER ||--o{ USUARIO_EVENTO : participa
    EVENT ||--o{ USUARIO_EVENTO : recibe
    USER {
        long id PK
        string dni
        string userRole
    }
    EVENT {
        long id PK
        string eventName
        date eventDate
        time eventTime
        string eventLocation
        string eventStatus
    }
    USUARIO_EVENTO {
        long usuario_id FK
        long evento_id FK
    }
```

Usuarios y eventos mantienen una relación muchos a muchos mediante la tabla `usuario_evento`. Ambos cuentan con colecciones de etiquetas. La API devuelve identificadores de participantes en el DTO de eventos; no necesita serializar directamente toda la relación JPA.

### Reglas de negocio

| Perfil o condición | Comportamiento en el listado personalizado |
| --- | --- |
| `ADMIN` | Puede consultar todos los eventos y administrarlos. No se inscribe. |
| `USER` | Consulta los eventos destinados a sus colectivos o con etiqueta `TODOS`. |
| Borrador o cancelado | No aparece en el listado personalizado del usuario ordinario. |
| Lista abierta | Permite inscripción si el usuario cumple las reglas de visibilidad. |

Etiquetas disponibles: `ESO`, `BACHILLER`, `FP`, `PROFESORADO`, `TODOS`.

Estados disponibles: `BORRADOR`, `LISTA_ABIERTA`, `LISTA_CERRADA`, `FINALIZADO`, `CANCELADO`. La existencia de estos estados no implica todavía una máquina de transiciones formal.

## API REST

Prefijo común: `/eventide`. Respuestas y cuerpos de eventos en JSON.

| Método | Ruta | Operación |
| --- | --- | --- |
| POST | `/auth/login` | Validar credenciales y devolver el perfil |
| GET | `/data/eventFields` | Consultar etiquetas y estados |
| GET | `/events` | Listar eventos |
| GET | `/events/{id}` | Consultar un evento |
| GET | `/events/user/{userID}` | Listado personalizado |
| POST | `/events/admin/{userID}` | Crear un evento |
| PUT | `/events/admin/{id}/{userID}` | Actualizar un evento |
| DELETE | `/events/admin/{id}/{userID}` | Eliminar un evento |
| POST | `/events/{id}/register/{userID}` | Inscribir a un usuario |
| DELETE | `/events/{id}/register/{userID}` | Dar de baja una inscripción |

Ejemplo de cuerpo para crear o actualizar un evento:

```json
{
  "eventName": "Taller de programación",
  "eventDesc": "Introducción al desarrollo de software",
  "eventDate": "2027-01-20",
  "eventTime": "10:00:00",
  "eventLocation": "Aula de informática",
  "eventStatus": "LISTA_ABIERTA",
  "cursosTags": ["FP"]
}
```

Los DTO de respuesta añaden `id` y `regUsersID`. Los códigos de error y el contrato completo se unificarán en una futura especificación OpenAPI.

## Desarrollo local

**Requisitos:** JDK 17 o compatible, Docker con Compose (o una instancia PostgreSQL existente) y acceso a Internet para descargar las dependencias Maven.

```bash
git clone https://github.com/IvaBagba/Eventide_Api.git
cd Eventide_Api
docker compose up -d postgres
```

El servicio PostgreSQL del Compose utiliza el puerto 5432 y la base `eventide`. Para la configuración principal, establece las siguientes variables de entorno con los valores de tu base local. Utiliza credenciales de desarrollo propias.

| Variable | Ejemplo |
| --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/eventide` |
| `SPRING_DATASOURCE_USERNAME` | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de tu instancia local |
| `PORT` | `8081` para conectar con la app local; por defecto, 8080 |

```bash
./mvnw spring-boot:run
```

En Windows utiliza `mvnw.cmd spring-boot:run`.

Validación básica desde el entorno local (ajusta el puerto si procede):

```bash
curl http://localhost:8081/eventide/data/eventFields
./mvnw test
```

Actualmente se incluye una prueba de carga del contexto Spring. Requiere una base de datos configurada; la ampliación de pruebas de negocio e integración está pendiente. La aplicación incluye inicialización de datos de demostración: debe limitarse a entornos locales antes de desplegar para usuarios reales.

### Despliegue

El repositorio incluye configuración para Railway mediante [railpack.json](railpack.json), con Java 21 y Maven 3.9.15 en el entorno de despliegue. La compilación del proyecto declara Java 17. Las credenciales de la base se inyectan por variables de entorno. El estado del despliegue no se garantiza desde este README.

## Roadmap

La prioridad es completar los fundamentos del backend antes de ampliar el alcance del producto. Las siguientes tareas son propuestas pendientes, no funcionalidades disponibles.

| Fase | Prioridad | Objetivo |
| --- | --- | --- |
| 01 · Consolidación | Alta | Seguridad, contratos REST, validación y pruebas reproducibles |
| 02 · Rendimiento | Alta | Consultas eficientes, integridad y observabilidad |
| 03 · Producto | Media | Gestión avanzada de participantes y comunicación |
| 04 · Datos | Exploración | Métricas de participación y análisis agregado |

### 01 · Seguridad y calidad
- [ ] Integrar autenticación y autorización completas con Spring Security (evaluar sesiones o tokens).
- [ ] Aplicar gestión segura de configuración, separar datos de demostración y restringir CORS por entorno.
- [ ] Validar DTO con Bean Validation y unificar errores HTTP con un manejador global.
- [ ] Definir y comprobar transiciones válidas del ciclo de vida del evento.
- [ ] Añadir OpenAPI y pruebas unitarias, de integración con PostgreSQL y de autorización.

### 02 · Rendimiento y operación
- [ ] Llevar el filtrado por etiquetas y estados a consultas JPA paginadas; medir rendimiento antes y después.
- [ ] Revisar carga de relaciones, consultas N+1, índices y proyecciones DTO.
- [ ] Reforzar integridad y concurrencia de inscripciones, con restricciones únicas y operaciones transaccionales.
- [ ] Gestionar migraciones reproducibles con Flyway o Liquibase y fijar la versión de PostgreSQL.
- [ ] Automatizar compilación y pruebas en CI; incorporar logs estructurados, métricas y monitorización con Actuator.

### 03 · Evolución del producto
- [ ] Aforo máximo, lista de espera y promoción automática de participantes.
- [ ] Registro de asistencia, historial de inscripciones y exportación controlada para administradores.
- [ ] Notificaciones y recordatorios de apertura, inscripción o cambios en los eventos.
- [ ] Organización por centros o grupos, con permisos y aislamiento de datos.

### 04 · Datos y analítica
- [ ] Cuadro de indicadores con asistencia, ocupación y evolución temporal de la participación.
- [ ] Exportación de datos agregados para analizar la demanda por tipo de actividad.
- [ ] Evaluar recomendaciones y previsiones de demanda cuando existan datos suficientes, aplicando minimización y privacidad.

## Proyecto relacionado

La interfaz de usuario se desarrolla en [Eventide App](https://github.com/IvaBagba/Eventide_App), con Kotlin y Compose Multiplatform. Ambos repositorios están pensados para evolucionar coordinadamente, manteniendo el backend como fuente de verdad del dominio.

**Autor:** [Iván Baguena](https://github.com/IvaBagba).

# fixgo-execution-service

Microservicio de ejecución técnica de FixGo: confirmación de propiedad, informe de servicio y garantía.

**Fase 1:** RF4.3 (verificación de propiedad), RF4.4 (informe de servicio) y RF4.9 (garantía) del SRS 3.1.

| Dato | Valor |
|---|---|
| Puerto | 8085 |
| Base de datos | `fixgo_execution` (MySQL) |
| Migraciones | Flyway (`src/main/resources/db/migration`) |
| Hibernate | `ddl-auto=validate` |
| Swagger | http://localhost:8085/swagger-ui.html |
| Responsable | Gabriel Tijaro Jiménez |

## Arranque local

### Opción 1 — Docker Compose (MySQL 8)
1. Copiar `.env.example` a `.env` (opcional; valores por defecto: puerto `3306` y clave `root123`).
2. Levantar la base de datos: `docker compose up -d`
3. Ejecutar el servicio: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`)

### Opción 2 — MySQL existente
1. Crear la base de datos vacía `fixgo_execution` en MySQL 8.
2. Exportar variables de entorno: `DB_PORT=3306` y `DB_PASSWORD=su_clave` (opcionales: `WORK_ORDER_INTEGRATION_ENABLED=false`, `WORK_ORDER_BASE_URL=http://localhost:8084`).
3. Ejecutar: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`)

## Pruebas

- Pruebas unitarias y `@WebMvcTest` (sin MySQL): `./mvnw test`
- Suite completa con arranque real contra MySQL (`Flyway` + `ddl-auto=validate`): `RUN_INTEGRATION_TESTS=true ./mvnw test`

## Reglas

- Solo se guardan ids de otros servicios (`requestId`, `professionalId`); no hay consultas a otras bases.
- Una confirmación de propiedad por solicitud (`UNIQUE(request_id)`).
- Un informe por ciclo: `UNIQUE(request_id, cycle)`. El ciclo lo calcula el servicio (1 para el primer informe, +1 por cada reapertura).
- Un nuevo ciclo solo se abre si el informe anterior tiene garantía vigente (días mayores a 0 y sin vencer en UTC) y con el mismo profesional (`RF4.9`).
- Garantía de 0 a 365 días; valor final mayor o igual a 0; trabajo realizado obligatorio; `photoReferences` opcionales en `report_photos`.
- Cada registro exitoso genera auditoría en `audit_log` (`RF7.1`) y notifica de forma síncrona a `work-order-service` con timeout de 2 s cuando `fixgo.work-order.enabled=true` (`RNF-12`).

## Endpoints

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/api/ownership-confirmations` | Listar confirmaciones |
| GET | `/api/ownership-confirmations/request/{requestId}` | Confirmación de una solicitud |
| GET | `/api/ownership-confirmations/request/{requestId}/exists` | Verificar si existe confirmación (`RN-07`) |
| POST | `/api/ownership-confirmations` | Confirmar propiedad |
| GET | `/api/service-reports` | Listar informes |
| GET | `/api/service-reports/{id}` | Buscar por id |
| GET | `/api/service-reports/request/{requestId}` | Historial de ciclos |
| GET | `/api/service-reports/request/{requestId}/latest` | Último informe |
| GET | `/api/service-reports/request/{requestId}/warranty-status` | Estado y vigencia de garantía (`RF4.9`) |
| POST | `/api/service-reports` | Registrar informe (calcula el ciclo) |
| GET | `/api/audit-logs` | Consultar auditoría (filtro opcional `?module=...`) |

Errores: 400 (datos inválidos), 404 (no existe), 409 (duplicado, otro profesional o garantía no vigente).

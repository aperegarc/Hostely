# Arquitectura

Monolito modular. Prioridad: corrección > simplicidad > escalabilidad. El nombre comercial no aparece en paquetes de dominio, tablas ni paths de API.

Última revisión: Fase 0.

---

## 1. Principios

1. El backend determina matching, saldo, autorización y PII.
2. El frontend es presentación. Sustituible sin reescribir el dominio.
3. No se crean entidades “por si acaso”.
4. Secretos solo por variables de entorno. Nunca en git.
5. Un módulo = un área de dominio, no una capa técnica global (`controller`, `service` sueltos en la raíz).

---

## 2. Stack

| Capa | Tecnología |
|------|------------|
| API | Java 21, Spring Boot 3.4, Maven |
| Persistencia | Spring Data JPA, Hibernate Spatial, Flyway |
| Seguridad | Spring Security, JWT (JJWT) |
| BD | PostgreSQL 16 + PostGIS (`postgis/postgis`) |
| Docs API | springdoc-openapi |
| Frontend (Fase 8) | React, TypeScript, Vite, React Router, Tailwind, Leaflet |
| Local | `docker-compose.yml` solo para PostGIS |
| Tests | JUnit 5, Spring Boot Test, PostGIS de docker-compose |

Package raíz: `com.platform`.

Display name: `app.display-name` (env `APP_DISPLAY_NAME`).

---

## 3. Estructura del repositorio

```text
/
  docs/
    product-decisions.md
    architecture.md
  docker-compose.yml
  .env.example
  backend/                 # Maven
  frontend/                # Vite (desde Fase 8)
```

Backend:

```text
com.platform
  PlatformApplication
  auth
  users
  catalog
  hostelries
  distributors
  needs
  coverage
  matching
  leads
  ratings
  reports
  credits
  analytics
  admin
  common          # errores, seguridad compartida, geo
```

Cada módulo de dominio contiene, según necesite: entidad, repositorio, servicio, DTOs, controlador. No hay `*Service2` ni tablas paralelas para “arreglar” el modelo: se corrige el modelo.

---

## 4. API

Prefijo: `/api/v1`.

JSON. Errores homogéneos (`code`, `message`, `details`). Validación Jakarta + reglas de dominio en servicios.

Contratos previstos (los nombres pueden refinarse; el significado no):

| Método | Path | Rol |
|--------|------|-----|
| POST | `/auth/register` | público |
| POST | `/auth/login` | público |
| GET | `/auth/me` | autenticado |
| GET/PUT | `/hostelries/me` | HOSTELER |
| GET/PUT | `/distributors/me` | DISTRIBUTOR |
| GET | `/catalog/categories` | autenticado |
| GET | `/catalog/establishment-types` | autenticado |
| POST/GET | `/needs` | HOSTELER |
| GET | `/needs/me` | HOSTELER |
| PUT | `/needs/{id}` | HOSTELER (dueño) |
| POST | `/needs/{id}/activate` | HOSTELER (dueño) |
| POST | `/needs/{id}/close` | HOSTELER (dueño) |
| GET/POST | `/distributor/coverage` | DISTRIBUTOR |
| PUT/DELETE | `/distributor/coverage/{id}` | DISTRIBUTOR (dueño) |
| POST | `/distributor/coverage/{id}/activate` | DISTRIBUTOR |
| POST | `/distributor/coverage/{id}/deactivate` | DISTRIBUTOR |
| GET | `/distributor/opportunities` | DISTRIBUTOR |
| GET | `/distributor/opportunities/{id}` | DISTRIBUTOR |
| POST | `/distributor/opportunities/{id}/introduce` | DISTRIBUTOR (conexión aceptada; plantilla + PDF de perfil) |
| GET/PUT | `/distributor/introductions/template` | DISTRIBUTOR (asunto y cuerpo por defecto) |
| GET | `/distributor/introductions/recipients` | DISTRIBUTOR (clientes conectados) |
| POST | `/distributor/introductions` | DISTRIBUTOR (multipart; uno o varios / grupo; PDF perfil o al momento) |
| GET/POST | `/distributor/mailing-groups` | DISTRIBUTOR |
| PUT/DELETE | `/distributor/mailing-groups/{id}` | DISTRIBUTOR (dueño) |
| POST/DELETE | `/distributor/mailing-groups/{id}/members` | DISTRIBUTOR |
| POST | `/distributor/opportunities/{id}/rating` | DISTRIBUTOR (conexión aceptada; nota 1–5) |
| POST | `/distributor/opportunities/{id}/report` | DISTRIBUTOR (conexión aceptada; negocio fantasma/cerrado) |
| GET | `/hostelries/me/matches` | HOSTELER |
| GET | `/hostelries/me/matches/{id}` | HOSTELER |
| POST | `/hostelries/me/matches/{id}/interest` | HOSTELER |
| POST | `/hostelries/me/matches/{id}/rating` | HOSTELER (conexión aceptada; nota 1–5) |
| POST | `/distributors/me/catalog` | DISTRIBUTOR (multipart PDF) |
| DELETE | `/distributors/me/catalog` | DISTRIBUTOR |
| GET | `/distributors/{id}/catalog` | autenticado (si el PDF es público o hay conexión) |
| GET | `/credits` | DISTRIBUTOR |
| GET | `/credits/transactions` | DISTRIBUTOR |
| POST | `/leads/{matchId}/unlock` | DISTRIBUTOR |
| GET | `/distributor/promotions` | DISTRIBUTOR |
| POST | `/distributor/promotions` | DISTRIBUTOR (multipart; cobra `ADS_CREDIT_COST`) |
| POST | `/distributor/promotions/{id}/pause` | DISTRIBUTOR |
| GET | `/hostelries/me/promotions` | HOSTELER (vitrinas vivas en su zona) |
| POST | `/hostelries/me/avatar` `/cover` `/photos` | HOSTELER |
| GET | `/distributor/opportunities/{id}/media/*` | DISTRIBUTOR (ficha visual del local, sin PII) |
| POST | `/admin/credits/grant` | ADMIN |
| GET | `/admin/reports` | ADMIN |
| POST | `/admin/reports/{id}/accept` | ADMIN (devuelve crédito y suspende el negocio) |
| POST | `/admin/reports/{id}/reject` | ADMIN |

Roles: `HOSTELER`, `DISTRIBUTOR`, `ADMIN`. El registro **nunca** asigna `ADMIN`.

---

## 5. Modelo de datos

Tablas genéricas (no `hostely_*`):

- `users` — email, password hash, role, status, consentimiento GDPR (`gdpr_consent_at`)
- `hostelries` — 1:1 user, tipo establecimiento, `location GEOGRAPHY(Point,4326)`, datos de contacto (PII), bio/avatar/cover
- `hostelry_photos` — galería del local (máx. 6)
- `promotions` — vitrina destacada pagada con créditos (`PROMO`), distinta del unlock
- `distributors` — 1:1 user, datos comerciales, `accepting_opportunities`, plantilla de correo (`intro_subject`, `intro_body`)
- `mailing_groups` / `mailing_group_members` — grupos de clientes conectados para envíos de catálogo por zona
- `categories`, `establishment_types`
- `distributor_categories`, `distributor_establishment_types`
- `products` — opcional, perfil, no matching
- `needs` — hostelry, category, status, expires_at
- `coverage_areas` — `geom GEOGRAPHY(Polygon,4326)`, active, area_km2
- `coverage_area_categories` — qué se reparte en cada zona (subconjunto del escaparate)
- `matches` — unique `(hostelry_id, distributor_id)`, status; una relación comercial
- `match_needs` — necesidades compatibles de ese par
- `interests` — unique por match
- `lead_unlocks` — unique `(match_id)`
- `credit_wallets` — balance cache + version
- `credit_transactions` — ledger append-only
- `credit_packages` — catálogo
- `analytics_events` — append-only
- `ratings` — nota 1–5 por match y parte; sin texto

Índices GiST en `hostelries.location` y `coverage_areas.geom`.

CRS: **4326** siempre. Evitar mezclar geometry/geography sin conversión.

---

## 6. Seguridad

- JWT stateless. CSRF desactivado (API).
- Autorización por rol **y** por recurso (el id de la URL debe pertenecer al caller).
- DTOs de oportunidad sin PII del hostelero. Un mapper dedicado; jamás devolver la entidad `Hostelry` en listados de oportunidades.
- Passwords: BCrypt.
- CORS restringido al origen del frontend.

---

## 7. Matching (implementación)

Servicio de dominio en `matching`. Disparado por necesidades y cobertura, no por el frontend.

Consulta conceptual:

```sql
Need ACTIVE
AND distributor.active AND accepting_opportunities
AND category match
AND establishment type match
AND ST_Covers(coverage_areas.geom, hostelries.location)
AND coverage_area_categories.category_id = needs.category_id
AND coverage_areas.active
```

Persistir `matches` como **un par hostelero × distribuidor**. Las necesidades compatibles viven en `match_needs`. Recalcular borra solo matches `OPEN` que se quedan sin necesidades.

---

## 8. Créditos (implementación)

Unlock atómico en una transacción:

1. Lock / versión del wallet.
2. Match pertenece al distribuidor autenticado.
3. No existe `lead_unlocks` para ese match.
4. Saldo >= coste.
5. Insertar transacción negativa.
6. Actualizar balance.
7. Insertar `LeadUnlock`.
8. Devolver DTO de contacto.
9. Evento `LEAD_UNLOCKED`.

Unique constraint en `lead_unlocks.match_id` como red de seguridad.

---

## 9. Frontend (Fase 8)

- `frontend/src/api/` — único lugar que habla HTTP.
- Rutas por rol. Guards de ruta no sustituyen la autorización del API.
- Leaflet + OSM solo para dibujar/ver zonas (y pin de ubicación del hostelero).
- Sin store global de “créditos calculados”: el saldo sale de `GET /credits`.

---

## 10. Infra local y deploy

Local:

```text
docker compose up -d     # PostGIS + Mailpit (SMTP 1025, UI http://localhost:8025)
cd backend && mvnw spring-boot:run     # puerto 8080
cd frontend && npm install && npm run dev   # puerto 5173
```

Tests de integración: la misma instancia PostGIS de Compose (`mvnw test` desde `backend/`). Testcontainers no se usa: Docker Desktop 4.x en Windows no expone un Engine API compatible con el cliente de Testcontainers.

Producción (Fase 10): perfil `prod` (`ALLOW_INSECURE_DEFAULTS=false`, `SPRINGDOC_ENABLED=false`, `JWT_SECRET` aleatorio). Health en `/actuator/health`. Rate limits en memoria por IP/usuario (login, registro, correo, subidas). GDPR mínimo: consentimiento en registro, páginas legales, minimización de PII. Checklist de lanzamiento: `docs/legal-launch.md`.

---

## 11. Tests mínimos por dominio

- Auth: registro, login, rol inválido, 401 sin token, no auto-ADMIN.
- Matching: dentro/fuera de zona, categoría, need inactiva, distribuidor inactivo.
- Créditos: saldo ok, insuficiente, doble unlock, ledger escrito.
- Seguridad: hostelero no lee PII ajena; distribuidor no lee contacto bloqueado; no se modifican recursos ajenos.

---

## 12. Cómo evolucionar

Nuevos módulos solo si hay un límite de dominio real. No extraer microservicios. Si el frontend se rediseña (Etapa B), este documento no debería exigir cambios de tablas salvo que el producto haya cambiado.

# Prompt: rediseño completo del frontend de Hostely

Copia este documento en un chat de agente (o di: *ejecuta `docs/frontend-redesign-prompt.md`*). El objetivo es **sustituir la UI provisional** por un producto usable, coherente con el negocio y eficiente. **No se implementa dominio nuevo.**

Antes de tocar código, lee:

- [`docs/product-decisions.md`](product-decisions.md) — fuente de verdad de producto
- [`docs/architecture.md`](architecture.md) — API, stack, límites
- [`frontend/src/App.tsx`](../frontend/src/App.tsx) — rutas actuales
- [`frontend/src/api/types.ts`](../frontend/src/api/types.ts) y [`frontend/src/api/client.ts`](../frontend/src/api/client.ts) — contratos

Responde siempre en **español**. Copy de la UI en español de hostelería (Galicia).

---

## 1. Misión

Hostely (nombre comercial provisional; no aparece en URLs ni paquetes) es un **marketplace B2B** que conecta **hosteleros** (gratis) con **distribuidores**. No vendemos software. Vendemos **oportunidades comerciales**.

Propuesta:

> Regístrate gratis. Solo pagas cuando encuentras una oportunidad para tu negocio.

Hipótesis a validar: **¿el distribuidor gasta (o pide) créditos para desbloquear un negocio que ya mostró interés?**

El frontend actual es **Etapa A**: funcional, beige/stone, dashboards que dicen “Hola”, lat/lng a mano, estados en inglés crudo. Este trabajo es **Etapa B**: rediseño completo de presentación. El backend ya determina matching, saldo, autorización y PII.

Cuando termines, un hostelero y un distribuidor deben poder completar su funnel en móvil y escritorio sin preguntar “¿y ahora qué?”.

---

## 2. Restricciones duras

1. **No cambiar el backend**, migraciones, DTOs Java ni contratos `/api/v1`.
2. React **no calcula** matching, saldo ni visibilidad de contacto. Solo pinta lo que devuelve la API. Ocultar PII con CSS está **prohibido**.
3. Stack obligatorio: React 19, Vite, TypeScript, React Router 7, Tailwind 4, Leaflet / react-leaflet. Proxy Vite `/api` → `http://localhost:8080`.
4. Reutilizar y, si hace falta, ampliar [`frontend/src/api/client.ts`](../frontend/src/api/client.ts) y [`frontend/src/api/types.ts`](../frontend/src/api/types.ts). No añadas Redux, React Query, ni UI kits pesados (MUI, Ant, shadcn de más de lo necesario). Un sistema de componentes propio basta.
5. **Fuera de alcance:** landing SEO/marketing, Stripe, chat, pedidos, facturación, logística, opiniones con texto, CRM, app nativa, posicionamiento patrocinado, directorio público.
6. El registro **nunca** ofrece rol `ADMIN`.
7. Nombre comercial: “Hostely” o “Marketplace hostelería” en la chrome. No meterlo en paths.
8. En la UI no uses jerga de CRM: nada de *lead*, *unlock*, *pipeline*. Di **solicitud**, **aceptar conexión**, **crédito**, **proveedor**, **cliente**.

---

## 3. Idea de negocio → implicaciones de diseño

| Actor | Paga | Recibe | Cómo debe sentirse la UI |
|-------|------|--------|--------------------------|
| Hostelero | Nada | Proveedores que pueden atenderle | Elige suministro, no se “apunta a un listado” |
| Distribuidor | 1 crédito = 1 cliente | Hosteleros que ya pidieron contacto | Primero lo cobrable; lo demás es contexto |
| Admin | Nada | Operación en Galicia | Moderación clara, otorgar créditos sin fricción |

Reglas que el diseño debe **gritar**:

- El hostelero inicia el interés. El distribuidor **no puede pagar** un contacto frío (`HOSTELERO_NOT_INTERESTED`).
- Un match = **un hostelero × un distribuidor**, con N necesidades. Se cobra **una** vez el contacto.
- Las conexiones aceptadas **siguen visibles** aunque se cierren las necesidades.
- La nota 1–5 (sin texto) se ve **antes** de gastar créditos o de mostrar interés. No se publica quién votó.
- Matching: necesidad ACTIVE + distribuidor activo que acepta oportunidades + **zona activa que cubre el punto y reparte esa categoría** + tipo de establecimiento. El escaparate dice qué vende la empresa; **cada zona** dice qué se reparte ahí (subconjunto).

Lanzamiento geográfico: **Galicia**. Mapas centrados por defecto en ~`[42.55, -8.1]`, zoom 8.

---

## 4. Funnel (no lo rediseñes; exprésalo mejor)

```
Hostelero completa negocio (punto geográfico)
        ↓
Publica necesidad ACTIVE
        ↓
Matching en backend (geo + categoría de zona + tipo)
        ↓
Hostelero ve escaparate (PDF si es público) → “Me interesa”
        ↓
Distribuidor ve solicitud (sin teléfono/email/dirección exacta del hostelero)
        ↓
Gasta 1 crédito → ambos ven contacto
        ↓
Distribuidor puede enviar ficha + PDF por correo (un clic)
        ↓
Ambos valoran 1–5 (sin texto)
```

Estados **Need:** `DRAFT` → `ACTIVE` → `CLOSED` | `EXPIRED`. Solo `ACTIVE` genera matches. La UI actual crea y activa en un paso: **mantén un paso**.

Estados **Match:** `OPEN` → `INTERESTED` → `UNLOCKED` → `CONTACTED` → `CLOSED`.

Copy de estados (nunca el enum crudo):

| Código | Hostelero | Distribuidor |
|--------|-----------|--------------|
| OPEN | Compatible | Compatible, sin interés |
| INTERESTED | Interés enviado | El hostelero está interesado |
| UNLOCKED | Conexión aceptada | Conexión aceptada |
| CONTACTED | Ya hay contacto | Ficha enviada |
| CLOSED | Cerrada | Cerrada |
| ACTIVE (need) | Activa | — |
| DRAFT | Borrador | — |
| CLOSED / EXPIRED (need) | Cerrada / Caducada | — |

---

## 5. Inventario de funciones (todas deben seguir existiendo)

Base URL del cliente: `VITE_API_URL` o `/api/v1`. JWT en `localStorage` (`token`, `user`). Errores `{ code, message, details }`.

### 5.1 Público

| Ruta | Qué hace |
|------|----------|
| `/login` | Email + contraseña. Admin → `/app/admin/users`. Resto → `/app/dashboard`. |
| `/register` | Email, contraseña ≥ 8, rol Hostelero/Distribuidor, checkbox GDPR obligatorio. Tras OK → `/app/profile`. |

Hoy el form está huérfano en `max-w-lg`. Debe haber **propuesta de valor** al lado (o encima en móvil), distinta por rol elegido:

- Hostelero: “Encuentra proveedores de tu zona. Es gratis.”
- Distribuidor: “Solo pagas cuando un hostelero te ha pedido contacto.”

Sin landing extra ni rutas de marketing.

### 5.2 Hostelero (`HOSTELER`)

Nav: Inicio · Negocio · Necesidades · Proveedores. En **móvil**, barra inferior con esos cuatro (Inicio / Necesidades / Proveedores / Negocio).

**Inicio** (`/app/dashboard`): métricas con siguiente acción, no “Hola”.

- Necesidades activas → publicar
- Tus proveedores (conexión aceptada) → ver contactos
- Compatibles
- Esperando respuesta (interés enviado, aún no aceptado)

**Negocio** (`/app/profile`): `GET/PUT /hostelries/me`.

- Nombre comercial, tipo de establecimiento (catálogo), ciudad, provincia, dirección, contacto, teléfono, email.
- **Ubicación en mapa** (clic y, si el usuario lo permite, geolocalización). Sigue enviando `latitude` / `longitude` al API. No dejes lat/lng como único control.
- Sin perfil (404) no hay matching: la UI debe bloquear el resto con una puerta de onboarding.

**Necesidades** (`/app/needs`): `GET /needs/me`, `POST /needs`, `POST /needs/{id}/activate`, `POST /needs/{id}/close`.

- Publicar: categoría + título corto → crear y activar.
- Listar con estado en español y cerrar las activas.
- Vacío: “Publica qué te falta (bebidas, congelados, limpieza…) y te mostramos quién reparte eso en tu zona.”

**Proveedores** (`/app/matches`): `GET /hostelries/me/matches`.

Orden de secciones:

1. **Tus proveedores** (`connectionAccepted`) — teléfono/email clicables (`tel:`, `mailto:`)
2. **Esperando respuesta** (`interested && !connectionAccepted`)
3. **Compatibles** (el resto)

Cada tarjeta: empresa, categorías de las needs, ciudad, nota media, badge de catálogo PDF si `catalogAvailable`.

**Detalle** (`/app/matches/:id`): `GET /hostelries/me/matches/{id}`, `POST .../interest`, `POST .../rating`, escaparate.

- Componente tipo `DistributorShopWindow`: empresa, descripción, nota, categorías, tipos que atiende, zonas (`coverageAreaNames`, ya vienen como `"Nombre (Bebidas, Alimentación)"`), productos, PDF.
- PDF: `GET /distributors/{id}/catalog` (blob). Público si el distribuidor lo marcó; si no, solo con conexión aceptada. El backend decide; si 403/404, copy claro.
- “Me interesa” solo si aún no hay interés y hay needs activas.
- Contacto del distribuidor **solo** si la API lo manda (`phone` / `email` en el DTO público).
- Valoración 1–5 sin texto solo con conexión aceptada.

### 5.3 Distribuidor (`DISTRIBUTOR`)

Nav escritorio: Inicio · Oportunidades · Zonas · Escaparate · Créditos. Móvil: Inicio · Oportunidades · Zonas · Más (escaparate, créditos, negocio).

**Inicio:** solicitudes cobrables primero, luego clientes, compatibles sin interés, saldo y coste de aceptar (`GET /credits` → `balance`, `unlockCost`).

**Oportunidades** (`/app/opportunities`): `GET /distributor/opportunities`.

Secciones:

1. **Solicitudes de contacto** (`hosteleroInterested && !unlocked`) — aquí sí hay CTA de aceptar
2. **Tus clientes** (`unlocked`) — nombre comercial si la API lo revela; enviar ficha
3. **Compatibles sin interés** — copy explícito: no se pueden gastar créditos; aún no te han pedido nada

Antes del unlock la API **no** incluye teléfono, email, dirección exacta ni (hasta aceptar) `tradeName`. No los inventes en UI.

**Detalle** (`/app/opportunities/:id`):

- Needs, ciudad/provincia, tipo de establecimiento, nota del hostelero (`rating`).
- Si hay interés y no está unlocked: confirmar **“Aceptar conexión · N crédito(s)”** con saldo visible. `POST /leads/{matchId}/unlock`.
- Si hay `contact`: ficha, `POST /distributor/opportunities/{id}/introduce`, valorar `POST .../rating`.
- Correo local: si `mail.localCapture` o aún no se ha enviado, explicar que **Mailpit no es Gmail**. Enlace a `mail.inboxUrl` o `http://localhost:8025`. Tras enviar: destino `mail.sentTo`. Componente actual: `MailDeliveryNote`.
- Compatible sin interés: bloque explicativo, **sin** botón de pagar.

**Zonas** (`/app/coverage`): Leaflet.

- `GET/POST /distributor/coverage`, `PUT/DELETE /distributor/coverage/{id}`, activate/deactivate.
- Crear: nombre + polígono (≥ 3 clics, anillo cerrado) + `categoryIds` (obligatorio, no vacío, **subconjunto** de las categorías del escaparate).
- Editar categorías de una zona existente: `PUT` con el polígono que ya viene en la respuesta (el usuario no debe redibujar para cambiar bebidas/alimentación).
- Avisos de área grande y solapes (`warnings`). Errores: `AREA_TOO_SMALL`, `AREA_TOO_LARGE`, `CATEGORY_NOT_IN_CATALOG`, `CATALOG_CATEGORIES_REQUIRED`.
- Sin categorías en escaparate: enlace a Escaparate, no dejes guardar la zona.
- Chips de categoría visibles en la lista y, si es razonable, en el polígono (tooltip o leyenda). Ejemplo de negocio: zona 1 alimentación, zona 2 bebidas, zona 3 congelados y bebidas.

**Escaparate** (`/app/profile`): `GET/PUT /distributors/me`.

- Empresa, descripción (máx. 1000), contacto, teléfono, email, ciudad/provincia.
- `acceptingOpportunities`.
- Categorías que vende y tipos de establecimiento que atiende (checkboxes del catálogo).
- PDF: `POST /distributors/me/catalog` multipart (`file` + query/campo `publicCatalog`), `DELETE` para quitar. Máx. 10 MB, solo PDF.
- Productos opcionales: `GET/POST /distributors/me/products`, `DELETE .../products/{id}`. No entran en el matching; son vitrina.
- Explica que al quitar una categoría del escaparate se recorta de las zonas.

**Créditos** (`/app/credits`): saldo, coste, ledger `GET /credits/transactions`. Copy: un crédito abre un cliente; en el MVP los otorga un admin; packs/Stripe fuera.

### 5.4 Admin (`ADMIN`)

Nav: Usuarios · Necesidades · Conexiones · Créditos.

- Usuarios: `GET /admin/users` (página `content`), suspender/activar. Mostrar email, rol, ciudad, IDs copiables (sirven para otorgar créditos).
- Necesidades: `GET /admin/needs`.
- Conexiones: `GET /admin/matches` (hostelero → distribuidor, estado, needs).
- Otorgar: `GET /admin/distributors` + `POST /admin/credits/grant` `{ distributorId, amount, reason }`.

Admin ve PII de operación; no rediseñes eso como escaparate público.

### 5.5 Catálogo (solo lectura en UI de negocio)

`GET /catalog/categories` y `GET /catalog/establishment-types`.

Categorías: Bebidas, Alimentación, Frescos, Congelados, Cafés e infusiones, Limpieza, Equipamiento, Vajilla y menaje, Envases y desechables, Uniformes.

Tipos: Restaurante, Bar, Cafetería, Hotel, Hostal / pensión, Pub, Discoteca, Catering, Comida rápida, Pastelería.

---

## 6. Contratos API que la UI debe respetar (prefijo `/api/v1`)

Auth: `POST /auth/register`, `POST /auth/login`, `GET /auth/me`. Header `Authorization: Bearer`.

| Uso | Método y path |
|-----|----------------|
| Perfil hostelero | `GET/PUT /hostelries/me` |
| Perfil distribuidor | `GET/PUT /distributors/me` |
| Catálogo PDF propio | `POST/DELETE /distributors/me/catalog` |
| Ver PDF | `GET /distributors/{id}/catalog` |
| Productos | `GET/POST /distributors/me/products`, `DELETE .../{id}` |
| Needs | `POST/GET /needs`, `GET /needs/me`, `PUT /needs/{id}`, `POST .../activate`, `POST .../close` |
| Zonas | `GET/POST /distributor/coverage`, `PUT/DELETE /distributor/coverage/{id}`, `POST .../activate\|deactivate` |
| Oportunidades | `GET /distributor/opportunities`, `GET .../{id}` |
| Introducir | `POST /distributor/opportunities/{id}/introduce` |
| Valorar (dist.) | `POST /distributor/opportunities/{id}/rating` `{ score: 1-5 }` |
| Matches hostelero | `GET /hostelries/me/matches`, `GET .../{id}` |
| Interés | `POST /hostelries/me/matches/{id}/interest` |
| Valorar (host.) | `POST /hostelries/me/matches/{id}/rating` |
| Unlock | `POST /leads/{matchId}/unlock` |
| Wallet | `GET /credits`, `GET /credits/transactions` |
| Admin | `/admin/users`, suspend/activate, `/admin/needs`, `/admin/matches`, `/admin/distributors`, `POST /admin/credits/grant` |

DTOs relevantes (campos que el rediseño debe seguir mostrando):

- `PublicOpportunity`: `needs`, `hosteleroInterested`, `unlocked`, `introductionSent`, `catalogAvailable`, `rating`, `myScore`, `contact?`, `mail?` (`sentTo`, `localCapture`, `inboxUrl`), `tradeName?` solo tras unlock.
- `HostelryMatch`: `interested`, `connectionAccepted`, `needs`, `distributor` (`DistributorPublic` con `coverageAreaNames`, `rating`, contacto opcional).
- `CoverageAreaResponse`: `polygon`, `categories`, `warnings`, `areaKm2`, `active`.
- `UpsertCoverageRequest`: `name`, `polygon`, `categoryIds` (mín. 1).

Códigos de error a mapear (amplía `errorMessage` si falta alguno):

- `HOSTELERO_NOT_INTERESTED`, `INSUFFICIENT_CREDITS`, `CONNECTION_NOT_ACCEPTED`
- `FILE_TOO_LARGE`, `INVALID_FILE`, `MAIL_SEND_FAILED`
- `CATEGORY_NOT_IN_CATALOG`, `CATALOG_CATEGORIES_REQUIRED`
- `AREA_TOO_SMALL`, `AREA_TOO_LARGE`, `INVALID_GEOMETRY`
- 404 de función → “reinicia el backend” solo si el path no existe; 404 de recurso → “no encontrado”

---

## 7. Dirección de diseño (sistema concreto, no “hazlo bonito”)

### Tono

Herramienta **HORECA gallega**: cálida, seria, densa. Papel, tinta, oliva. Ni CRM azul SaaS ni landing de restaurante con fotos de pulpo. Debe parecer que un mayorista y un jefe de cocina pueden usarla a las 11 de la mañana.

### Tokens (Tailwind / CSS)

Define variables en `index.css` (o `@theme`) y úsalas. No dejes hex sueltos por las páginas.

| Token | Valor sugerido | Uso |
|-------|----------------|-----|
| `--bg` | `#f3eee4` | Fondo app |
| `--surface` | `#fffdf8` | Cards |
| `--ink` | `#1c1917` | Texto |
| `--ink-muted` | `#57534e` | Secundario |
| `--line` | `#e7e0d4` | Bordes |
| `--accent` | `#3f5c4a` | CTA primario, nav activa |
| `--ok` | `#ecfdf3` / texto `#166534` | Conexión aceptada |
| `--wait` | `#fff7ed` / texto `#9a3412` | Esperando / interés |
| `--danger` | `#fef2f2` / texto `#b91c1c` | Solo errores |
| Radio card | `1rem` | — |
| Radio botón | `0.75rem` | — |
| Sombra | `0 1px 2px rgb(28 25 23 / 6%)` | Cards, no sombras teatrales |
| Fuente | `"Source Serif 4"` o `"Fraunces"` en títulos (un peso), Inter/system en UI | Contraste editorial vs. operacional |
| Breakpoints | móvil `< 768`, mapa a pantalla completa ≥ 768 | — |

Tipografía: títulos de pantalla 1.5–1.75rem, no hero de 48px dentro de la app. Densidad alta en listas; aire en detalle y confirmaciones de pago de créditos.

### Layout

- **AppShell:** cabecera con marca, nav por rol, email recortado, salir. Fondo `--bg`, cabecera `--surface` con borde `--line`.
- Contenido `max-w-5xl` (listas) / `max-w-3xl` (forms). Zonas: el mapa puede ir a `max-w-6xl`.
- **Móvil hostelero:** `padding-bottom` para no tapar con la barra; targets ≥ 44px.
- Un **CTA primario por pantalla**. Secundarios en outline.

### Jerarquía comercial (CTA canónicos)

| Pantalla | CTA |
|----------|-----|
| Necesidades | Publicar |
| Detalle proveedor | Me interesa |
| Detalle oportunidad (solicitud) | Aceptar conexión |
| Cliente aceptado | Enviar ficha y catálogo |
| Zonas | Guardar zona |
| Escaparate | Guardar perfil |
| Admin créditos | Otorgar |

### Estados de UI

Toda pantalla de lista necesita:

1. **Carga** — esqueleto (pulsing bars), no un vacío blanco.
2. **Vacío** — una frase + enlace al siguiente paso (sin perfil → negocio; sin need → publicar; sin zona → dibujar; sin créditos → “pide a un admin”).
3. **Error** — banner con copy de `errorMessage`.
4. **Éxito** — feedback breve (perfil guardado, ficha enviada).

Badges: 3 tonos (`ok` / `wait` / `neutral`) como ahora, con los nuevos colores.

### Mapas

- Hostelero: un marcador draggable o click-to-set; reverse-geocode no es obligatorio (ciudad/provincia siguen siendo campos).
- Distribuidor: polígono de dibujo + polígonos guardados; no exijas librerías extra de edición si el click-to-draw actual cubre el MVP, pero **mejora la guía** (“3 clics mínimo”, deshacer último punto, borrar dibujo).
- Leaflet tiles OSM. Contenedor con altura fija (p. ej. 420–520px) y `overflow-hidden` + radio.

### Auth

Dos columnas en desktop: izquierda valor (3 viñetas del funnel), derecha form. Móvil: valor compacto + form. Enlace cruzado login/registro.

---

## 8. Eficiencia (UX y código)

### Producto

- **Puerta de onboarding:** tras login, si `GET /hostelries/me` o `GET /distributors/me` es 404, redirige a `/app/profile` y muestra un aviso persistente hasta guardar. No dejes publicar needs ni dibujar zonas contra un 400 opaco.
- Distribuidor nuevo: orden sugerido Escaparate (categorías + tipos) → Zonas (qué se reparte) → Oportunidades.
- Hostelero nuevo: Negocio (mapa) → Necesidad → Proveedores.
- Confirmación de unlock: modal o panel con coste, saldo restante estimado y “El hostelero ya pidió contacto”.
- Guardar categorías de zona **sin redibujar**.
- Listas por funnel, no un dump cronológico único.

### Código

- `Promise.all` para fetches independientes (dashboard, coverage + perfil, credits + txs).
- Un `load()` por página; evita dos `useEffect` que pisan estado.
- Extrae: `StatusBadge`, `EmptyState`, `ConfirmBar`, `NeedChips`, `ContactBlock`, `MailDeliveryNote`, `DistributorShopWindow`, `RatingView` / `RatingPicker`, `Page` / `Card` / `Field`.
- No dupliques mapeo de errores; centraliza en `errorMessage`.
- `CatalogPreview` ya revoca object URLs: conserva ese patrón.
- AuthContext puede quedarse; no hace falta `/auth/me` en cada navegación si el JWT vive en localStorage (el backend sigue autorizando).
- Páginas admin: puedes partir `AdminPages.tsx` en archivos por pantalla; no es obligatorio un data-grid.

### Accesibilidad

Labels en todos los inputs, `aria-label` en estrellas y en el mapa (“Haz clic para situar el negocio”), foco visible, contraste AA en texto muted sobre `--bg`. No dependas del color solo para el estado (badge + texto).

### Rendimiento percibido

Listas de decenas de items: no virtualices todavía. No cargues el PDF hasta que la tarjeta de catálogo esté en pantalla o el usuario abra el detalle. El mapa solo en rutas que lo necesitan.

---

## 9. Qué no romper

- Mailpit en local: copy honesto; cualquier email inventado “se envía” al buzón de desarrollo.
- Valoraciones **sin comentarios**.
- PDF público vs privado según flags del backend.
- Conexiones `UNLOCKED` / `CONTACTED` visibles para ambas partes aunque las needs estén cerradas.
- Categorías de zona ⊆ categorías del escaparate.
- Tests de contrato JSON del backend: si muestras PII antes de unlock, estás mintiendo; la API no la manda.
- `open-in-view` del backend es false: no pidas campos que el DTO no trae.
- Coste de unlock configurable (`unlockCost`); no hardcodees “1” en el copy principal, usa el valor de `/credits`.

---

## 10. Archivos actuales a sustituir o evolucionar

```
frontend/src/
  App.tsx
  index.css
  auth/AuthContext.tsx
  api/client.ts
  api/types.ts
  components/   AppShell, ProtectedRoute, ui, DistributorShopWindow,
                CatalogPreview, RatingStars, MailDeliveryNote
  pages/        Login, Register, Dashboard, HostelryProfile, DistributorProfile,
                Needs, HostelryMatches, HostelryMatchDetail, Opportunities,
                OpportunityDetail, Coverage, Credits, AdminPages
```

Puedes reorganizar carpetas (`pages/hosteler/`, `pages/distributor/`, `pages/admin/`) si las rutas públicas no cambian. Mantén las rutas de [`App.tsx`](../frontend/src/App.tsx) salvo que añadas redirects de onboarding.

---

## 11. Criterios de aceptación

El trabajo no está hecho si solo “se ve más bonito” en una captura.

- [ ] Sistema de tokens aplicado; no queda el beige genérico mezclado con stone-900 suelto.
- [ ] Login/registro con propuesta de valor; registro sigue pidiendo GDPR y rol no-admin.
- [ ] Puerta de perfil incompleto para hostelero y distribuidor.
- [ ] Hostelero sitúa el negocio en el mapa; el PUT sigue mandando lat/lng.
- [ ] Publicar necesidad en un paso; estados en español.
- [ ] Proveedores agrupados: aceptados → esperando → compatibles. Escaparate + PDF + Me interesa + estrellas.
- [ ] Distribuidor: solicitudes primero; no hay CTA de pagar en compatibles sin interés.
- [ ] Unlock muestra coste y saldo; errores de créditos traducidos.
- [ ] Introduce + aviso Mailpit + `sentTo` tras enviar.
- [ ] Zonas con categorías por polígono; PUT de categorías reutiliza geometría.
- [ ] Escaparate: categorías, tipos, PDF, productos, accepting.
- [ ] Créditos: saldo, coste, movimientos.
- [ ] Admin: las cuatro pantallas operativas.
- [ ] Móvil hostelero con nav inferior; desktop distribuidor con mapa usable.
- [ ] Vacío / carga / error en las listas principales.
- [ ] `npm run build` (tsc + vite) pasa.
- [ ] Verificación en navegador (o el sustituto disponible):
  1. Registro hostelero → perfil con mapa → need → lista de proveedores vacía o con matches.
  2. Registro distribuidor → escaparate → zona con categorías → oportunidades.
  3. Flujo interés → unlock → contacto visible en ambos lados → enviar ficha → Mailpit mencionado.
  4. Viewport ~375px y ~1280px en Inicio y en la lista principal de cada rol.

---

## 12. Cómo trabajar

1. Lee este prompt y los dos docs de `docs/`.
2. Implementa el sistema visual (`index.css`, `ui.tsx`, `AppShell`) antes de maquillar páginas sueltas.
3. Rediseña auth → puerta de perfil → hostelero → distribuidor → admin.
4. No dejes páginas a medias con el look viejo.
5. Verifica el funnel real contra API local (`http://localhost:5173`, backend `8080`, Mailpit `8025`).
6. No hagas commit a menos que te lo pidan.

Si algo del backend no existe en OpenAPI, no lo inventes: el dominio ya está; la UI es sustituible.

# Decisiones de producto

Este documento es la fuente de verdad del producto. El nombre comercial actual es provisional (`app.display-name`) y **no** forma parte del dominio, las tablas ni las URLs.

Última revisión: cualificación de necesidades, tope de proveedores por hostelero, créditos de bienvenida y resultado del trato.

---

## 1. Hipótesis a validar

Los distribuidores están dispuestos a pagar créditos para desbloquear el contacto de un negocio de hostelería que:

- tiene una **necesidad real y activa**;
- está **dentro de una zona activa** del distribuidor;
- busca una **categoría que esa zona reparte** (no basta con el escaparate general);
- es un **tipo de establecimiento** al que el distribuidor atiende.

Todo lo que no ayude a validar esta hipótesis queda fuera del MVP.

---

## 2. Qué vendemos

No vendemos software. Vendemos **oportunidades comerciales**.

Propuesta psicológica:

> Regístrate gratis. Solo pagas cuando encuentras una oportunidad para tu negocio.

- Hostelero: gratuito. Genera demanda.
- Distribuidor: cuenta gratuita. Paga al desbloquear un contacto.
- Los créditos se compran con **Stripe Checkout** (packs Starter / Growth / Business). En local, si no hay `STRIPE_SECRET_KEY`, sigue valiendo el **admin grant**.

---

## 3. Flujo del MVP

```
Hostelero publica Need ACTIVE
        ↓
Matching (geo + categoría de la zona + tipo + estado + capacidad)
        ↓
Match persistido (1 hostelero × 1 distribuidor, N necesidades)
        ↓
Hostelero ve perfil comercial del distribuidor (catálogo PDF si es público)
        ↓
Hostelero marca "Me interesa"
        ↓
Distribuidor ve una solicitud cualificada (sin PII del hostelero)
        ↓
Gasta créditos → acepta la conexión (LeadUnlock)
        ↓
Ambos ven el contacto
        ↓
Distribuidor puede enviar ficha + catálogo PDF por correo (texto editable, uno o varios, grupos)
        ↓
Tras aceptar, ambos pueden dejar una nota 1–5 (sin texto)
        ↓
Si el negocio no existe / no opera, el distribuidor reporta → admin acepta y se devuelve el crédito
```

El perfil del distribuidor es un escaparate: empresa, categorías, zonas, productos y PDF opcional.
El hostelero puede personalizar una ficha visual (bio, avatar, portada, hasta 6 fotos). Los proveedores compatibles la ven **antes** de aceptar; el teléfono, email y nombre comercial siguen ocultos hasta el unlock.
El teléfono/email de **ambos** se revela al aceptar la conexión.
Las conexiones aceptadas siguen visibles aunque se cierren las necesidades.

---

## 4. Por qué el interés lo inicia el hostelero

Si el distribuidor pagara por un negocio que nunca pidió contacto, el lead puede ser inútil y se pierde confianza en los créditos.

Decisión: **solo se puede aceptar (gastar créditos) cuando el hostelero ya mostró interés.**
Los matches `OPEN` son demanda compatible, no un lead cobrable.

---

## 5. Actores e incentivos

| Actor | Paga | Recibe | Incentivo |
|-------|------|--------|-----------|
| Hostelero | No | Proveedores que pueden atenderle | Encontrar suministro sin fricción |
| Distribuidor | Créditos al unlock | Leads cualificados en su zona | Acceso a demanda real, no a un directorio |
| Plataforma | Monetiza unlocks | Matching + protección de PII | Calidad de leads, no volumen vacío |
| Admin | No | Operación y moderación | Confianza y densidad en Galicia |

---

## 6. Alcance geográfico

- Lanzamiento: **Galicia**.
- El matching no limita por comunidad autónoma en código; la densidad se busca operativamente.
- Validación de zonas: un polígono no puede ser mayor que ~Galicia (35.000 km²) para evitar “toda España” accidental.

---

## 7. Estados (no mezclar Need y Match)

### Need (lado hostelero)

`DRAFT` → `ACTIVE` → `CLOSED` | `EXPIRED`

Una need `DRAFT` no genera matches. Solo `ACTIVE` entra al matching.

### Match (lado comercial)

`OPEN` → `INTERESTED` → `UNLOCKED` → `CONTACTED` → `CLOSED`

- Un `Match` es **un cliente (hostelero) y un distribuidor**, no una necesidad suelta.
- Si el hostelero pide bebidas y alimentación y el distribuidor cubre ambas, hay **una** oportunidad con dos necesidades. El unlock cobra **una** vez el contacto.
- Opportunity **no es una entidad**: es la proyección API de un `Match`.
- `Interest` lo crea el **hostelero** sobre ese proveedor. No implica unlock.
- El distribuidor no marca interés: acepta la conexión con créditos.
- `CONTACTED` puede quedar para una fase posterior si no hay UI; el dominio lo admite.

---

## 8. Matching

Se ejecuta **solo en backend**. Se materializa al:

- activar o actualizar una need `ACTIVE`;
- crear, editar o activar una zona de cobertura (incluido qué categorías reparte);
- cambiar las categorías del escaparate (se recortan las de las zonas que ya no venden).

Reglas (todas deben cumplirse):

1. Need `ACTIVE`.
2. Distribuidor activo y no suspendido.
3. `acceptingOpportunities = true`.
4. Existe una zona activa que **cubre el punto** y **incluye la categoría** de la need.
5. El tipo de establecimiento del hostelero está entre los que atiende el distribuidor.

El escaparate sigue diciendo qué vende la empresa. Cada zona dice qué reparte ahí (subconjunto). Zona 1 alimentación, zona 2 bebidas, zona 3 congelados y bebidas es válido.

Recálculo: se eliminan matches `OPEN` obsoletos. **No** se borran `INTERESTED` ni `UNLOCKED`.

Scoring ML, leads exclusivos y posicionamiento patrocinado: fuera.

---

## 9. Privacidad de contacto (regla crítica)

Hasta que exista un `LeadUnlock` válido para ese distribuidor y ese match:

- la API **no** incluye teléfono, email ni dirección exacta del hostelero;
- ocultar con CSS no es suficiente;
- tests de contrato JSON deben fallar si esos campos aparecen en oportunidades.

Tras el unlock se revelan únicamente: nombre comercial, persona de contacto, teléfono, email, dirección comercial.

El distribuidor puede enviar un correo de presentación a negocios **cuya conexión ya aceptó**:

- Destino = email de cada hostelero (un correo por negocio; nunca un BCC conjunto).
- Reply-to = email del distribuidor.
- El texto (asunto y cuerpo) es **editable**. Puede guardar una plantilla. Tokens: `{nombre}`, `{negocio}`, `{empresa}`, `{contacto}`, `{telefono}`, `{email}`, `{plataforma}`, `{catalogo}`.
- Puede enviarlo a **varios** de una vez (máx. 50) o a un **grupo** de clientes conectados (p. ej. un catálogo por zona).
- Adjunto: PDF del perfil, **un PDF subido solo para ese envío**, o ninguno. El PDF puntual no sustituye el del escaparate.
- Endpoints: `POST /distributor/opportunities/{id}/introduce` (plantilla + PDF de perfil), `POST /distributor/introductions` (multipart: matchIds y/o groupId, subject, body, catalogSource, file), CRUD de ` /distributor/mailing-groups`.
- El match pasa a `CONTACTED`.

**Local no es Gmail.** El SMTP apunta a Mailpit (`localhost:1025`, UI `http://localhost:8025`). Mailpit acepta cualquier destinatario inventado y marca el envío como correcto; el mensaje no sale a internet. La UI lo deja explícito (`mail.localCapture`, `mail.sentTo`, enlace al buzón). En producción hay que poner `MAIL_LOCAL_CAPTURE=false` y un SMTP real.

---

## 9b. Valoración (sin opiniones)

Antes de gastar créditos (distribuidor) o de mostrar interés (hostelero) se ve la **nota media** del otro negocio y el número de valoraciones.

Reglas:

- Solo nota numérica de 1 a 5. **No hay comentarios**: un texto podría incluir el nombre del negocio o de una persona.
- Solo se puede valorar cuando la conexión está aceptada (`UNLOCKED` o `CONTACTED`).
- Una valoración por parte y por relación comercial. Se puede cambiar la nota.
- La media es agregada: no se publica quién votó.

---

## 9c. Reporte de negocio fantasma

El distribuidor solo puede reportar **después** de aceptar la conexión (ya gastó el crédito y vio el contacto).

Motivos: negocio fantasma, cerrado, teléfono/email que no sirven, otro.

Un reporte por conexión. El admin ve el contacto publicado, acepta o rechaza:

- **Aceptar:** se anota `REFUND` por los créditos gastados en ese unlock y el hostelero pasa a `SUSPENDED` (deja de generar matches).
- **Rechazar:** no hay movimiento de saldo.

No hay chat ni texto libre largo: `details` es opcional, máximo 500 caracteres.

---

## 9d. Calidad del lead

Un distribuidor solo vuelve a comprar créditos si los leads convierten. Por eso:

- **Cualificación de la necesidad** (opcional para el hostelero): urgencia (`NOW`, `THIS_MONTH`, `EXPLORING`), compra mensual aproximada (`UNDER_300` … `OVER_3000`) y motivo del cambio (`NEW_OPENING`, `PRICE`, `SERVICE`, `MORE_OPTIONS`, `OTHER`). El distribuidor lo ve **antes** de gastar créditos. No es PII.
- **Tope de proveedores** (`LEADS_MAX_CONNECTIONS`, default 5): un hostelero no puede estar en contacto (interés o conexión aceptada) con más de N distribuidores a la vez mientras tenga necesidades activas. Al llegar al tope recibe `INTEREST_LIMIT_REACHED`; cerrar una necesidad cubierta libera hueco.
- **Competencia visible**: cada oportunidad incluye `otherProviders` (cuántos distribuidores más tienen ese contacto ahora). Promesa al distribuidor: nunca es una subasta masiva.
- **Resultado del trato**: tras aceptar, el distribuidor marca `WON` / `LOST` (`POST /distributor/opportunities/{id}/outcome`). Solo lo ve él. El embudo admin muestra clientes ganados y tasa de cierre (ganados / unlocks): es el dato de ROI para vender y para fijar precio por crédito.

---

## 10. Créditos

- Ledger append-only (`credit_transactions`).
- `wallets.balance` es caché con bloqueo optimista.
- **Créditos de bienvenida** (`CREDITS_WELCOME`, default 3): se regalan una vez al crear el perfil de distribuidor (`GRANT`, “Créditos de bienvenida”) para que el primer unlock no pida tarjeta.
- Coste de unlock: **1 crédito = 1 cliente**. Configurable (`CREDITS_UNLOCK_COST`, default 1).
- Packs Starter (10 / 29 €, 2,90 €/crédito), Growth (50 / 99 €, 1,98 €) y Business (100 / 179 €, 1,79 €). Cuanto más grande el pack, más barato el crédito. Precios **sin IVA**: Stripe añade el 21 % (`STRIPE_TAX_RATE_ID`), pide el CIF y envía factura. Compra con Stripe Checkout (`POST /credits/checkout`); el webhook `checkout.session.completed` anota `PURCHASE` con idempotencia por `stripe_session_id`.
- Admin puede otorgar créditos (`POST /api/v1/admin/credits/grant`) para demos y compensaciones.
- Un segundo producto, **vitrina destacada**, usa el mismo monedero pero **otro coste** (`ADS_CREDIT_COST`, default 10) y dura **7 días** (`ADS_DURATION_DAYS`). Tipo de transacción `PROMO`.
- El hostelero ve la **oferta** (titular, texto, foto, nombre comercial) en su inicio si está en una zona activa. **No ve teléfono ni email** hasta la conexión; el contacto sigue el flujo de siempre (“Me interesa” → el distribuidor acepta).
- Mientras la vitrina está viva, aceptar esas solicitudes **no cobra** el crédito de unlock (el 10 ya cubre esa semana). Al pausar o caducar, el unlock vuelve a costar 1. Pausar no devuelve los 10.
- Admin puede otorgar créditos (`POST /api/v1/admin/credits/grant`).
- Tras aceptar una conexión, el distribuidor puede **reportar el negocio** (fantasma, cerrado, contacto inútil). Un admin acepta el reporte: se **devuelve el crédito** gastado (`REFUND` en el ledger) y se **suspende el hostelero** para que no vuelva a entrar en el matching. Rechazar el reporte no mueve saldo.
- Doble unlock: unique `(lead_unlocks.match_id)` + transacción; no se cobra dos veces.

---

## 11. Zonas de distribución

- El **distribuidor** define dónde opera (polígonos). El hostelero no invita ni excluye distribuidores.
- Múltiples zonas por distribuidor: crear, editar, eliminar, activar/desactivar.
- Validación: polígono simple y cerrado (JTS), área mín. 0,5 km², área máx. 35.000 km², aviso si > 5.000 km².
- Lanzamiento: pines de hostelero y polígonos deben caer en **Galicia** (`app.geo.restrict-to-launch-region`, default true; apagado en tests).
- Solapes: permitidos, con aviso. No bloquean el guardado.

---

## 12. Catálogo y productos

- Matching por **categoría**, no por producto/SKU.
- Tipos de establecimiento y categorías se siembran para hostelería en Galicia.
- `Product` es opcional y de perfil (nombre + categoría). No entra en el motor de matching del MVP.
- Capacidad: flag `acceptingOpportunities`. No hay `maxActiveLeads` ni días de reparto en el MVP.

---

## 13. Frontend

Etapa A (este MVP): interfaz **funcional y provisional**. Sirve para validar flujos, no para branding.

Etapa B (fuera): rediseño completo cuando el dominio esté validado. El backend no debe acoplarse a pantallas concretas.

Regla: React no calcula matching, saldo ni visibilidad de PII. Solo pinta DTOs.

---

## 14. Analítica y funnel

Eventos mínimos a persistir:

- `USER_REGISTERED`
- `BUSINESS_CREATED` (perfil hostelero o distribuidor completado)
- `NEED_CREATED`
- `DISTRIBUTOR_COVERAGE_CREATED`
- `MATCH_CREATED`
- `INTEREST_CREATED`
- `LEAD_UNLOCKED`
- `INTRODUCTION_SENT`
- `RATING_SUBMITTED`
- `CREDITS_GRANTED`
- `HOSTELRY_REPORTED`
- `HOSTELRY_REPORT_ACCEPTED`
- `HOSTELRY_REPORT_REJECTED`
- `PROMOTION_PUBLISHED`

- `CREDITS_PURCHASED`
- `DISTRIBUTOR_INVITED`
- `INTEREST_REMINDED`
- `DEAL_WON` / `DEAL_LOST`
- `INTEREST_LIMIT_REACHED`

KPI principal del lanzamiento: **¿los distribuidores pagan (o piden créditos) por desbloquear?**

El admin ve el embudo en `GET /api/v1/admin/funnel`.

---

## 14b. Leads concretos y distribuidor anónimo (30-10-2026)

- **Cantidad en la necesidad.** El hostelero puede indicar cantidad por pedido + unidad (cajas, barriles, kg, litros, unidades), frecuencia de reparto y productos/marcas. El distribuidor ve «20 cajas por reparto · ≈ 174 cajas/mes» y cuántos de los 6 datos del pedido rellenó («Pedido detallado: 4 de 6»). Cantidad y unidad van juntas o ninguna.
- **Tope por necesidad.** Además del tope de 5 conexiones por local, cada necesidad se comparte con **3 distribuidores como máximo** (`LEADS_MAX_CONNECTIONS_PER_NEED`). Error `NEED_INTEREST_LIMIT_REACHED`. Así nadie paga por un cliente que han pedido todos.
- **Distribuidor anónimo hasta conectar.** El hostelero no ve nombre, contacto ni catálogo PDF del distribuidor hasta que este acepta. Ve un alias («Distribuidor de bebidas · Vigo»), categorías, productos, zonas, días de reparto, pedido mínimo, plazo de entrega y valoración. El nombre de la empresa se tapa también en la descripción, en los nombres de zona y en los anuncios de la vitrina. El catálogo deja de poder ser «público».
- Límite conocido: la imagen de un anuncio de vitrina o un texto con la marca mal escrita pueden identificar al distribuidor; se pide en el formulario que no la incluyan.

---

## 15. Fuera del MVP

Chat, pedidos, facturación ERP, logística, suscripciones, IA, app nativa, opiniones/reviews con texto, CRM, microservicios, Kafka, Kubernetes, landing/branding definitivos, directorio público SEO, expansión fuera de Galicia.

---

## 16. Cómo actualizar este documento

Si una fase cambia una regla de negocio, se actualiza **aquí** en el mismo cambio. No se deja la regla solo en código.

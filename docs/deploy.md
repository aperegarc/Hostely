# Publicar Hostely

Guía para poner Hostely en internet en un único servidor de la UE. Todo el stack está en
[`docker-compose.prod.yml`](../docker-compose.prod.yml): Postgres/PostGIS, el API, Caddy (HTTPS automático +
frontend) y una copia de seguridad diaria.

## 0. Titular: autónomo o empresa

No hace falta una SL para empezar. Un **autónomo** puede ser el titular de la web:

- Aviso legal y privacidad con tu nombre, NIF y domicilio (`VITE_LEGAL_*`).
- Alta censal en Hacienda (modelo 036/037) con el epígrafe de servicios de intermediación por internet, y alta en
  el RETA antes de empezar a cobrar de forma habitual.
- Stripe acepta cuentas de autónomo. Las facturas salen a tu nombre con IVA del 21 %.

Una SL compensa más adelante, cuando haya beneficios relevantes, socios o inversión (limita la responsabilidad).
Confírmalo con una gestoría: esto es orientativo, no asesoramiento fiscal.

Mientras la beta sea **gratuita** (créditos regalados por el admin), no hay facturación.

## 1. Lo que necesitas comprar o abrir

| Qué | Ejemplo | Coste aproximado |
|---|---|---|
| Servidor UE, 2 vCPU / 4 GB | Hetzner CX22 (Alemania/Finlandia) | 5–8 €/mes |
| Dominio | `hostely.es` (comprueba la marca en la OEPM) | ~10 €/año |
| Correo transaccional UE | Brevo (plan gratis: 300 correos/día) | 0 € al inicio |
| Pagos | Stripe (cuenta en modo live) | 1,5 % + 0,25 € por pago UE |
| Copia externa | Hetzner Storage Box 1 TB | ~4 €/mes |

## 2. DNS

- `A hostely.es` y `A www.hostely.es` → IP del servidor.
- Registros SPF, DKIM y DMARC que te dé el proveedor de correo. Sin ellos los correos de verificación acaban en spam.

## 3. Primer despliegue

```bash
ssh root@IP_DEL_SERVIDOR
curl -fsSL https://get.docker.com | sh
git clone https://github.com/aperegarc/Hostely.git && cd Hostely
cp .env.prod.example .env.prod   # rellénalo: contraseñas con `openssl rand -base64 32`
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Caddy pide el certificado HTTPS solo. El build de la web **falla a propósito** si faltan los datos legales del
titular, y ejecuta los tests de frontend antes de compilar.

Comprobación:

```bash
docker compose -f docker-compose.prod.yml ps          # api "healthy"
curl -I https://hostely.es                            # 200
```

Entra con `ADMIN_BOOTSTRAP_EMAIL` y, después, borra `ADMIN_BOOTSTRAP_PASSWORD` de `.env.prod`.

### Vigilancia (10 minutos, una vez)

1. `OPS_ALERT_EMAIL=tu@correo` en `.env.prod`. Recibirás:
   - **un correo por error grave** (un 500 o una tarea programada que falla), como mucho uno cada 15 min;
   - **el resumen de las 8:00**: altas, contactos, packs, reportes sin revisar, errores, última copia, copia
     externa y disco libre. Si dice «todo en orden», ese día no tienes que hacer nada.
2. Crea un monitor gratuito en UptimeRobot o Better Stack contra `https://hostely.es/healthz` cada 5 min.
   Te avisa si la web entera se cae (cuando la app ya no puede mandar correos).

## 4. Stripe

1. Producto: no hace falta crearlo, Checkout usa el precio de cada pack.
2. **Tax rate** “IVA 21 %”, *exclusive* → pega su id en `STRIPE_TAX_RATE_ID`.
3. Webhook `https://hostely.es/api/v1/billing/webhook`, evento `checkout.session.completed` → `STRIPE_WEBHOOK_SECRET`.
4. Checkout pide el CIF y la dirección del distribuidor y le envía la factura.

## 5. Actualizar

```bash
git pull
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Flyway aplica las migraciones nuevas al arrancar. CI (GitHub Actions) ejecuta los tests de backend y frontend y
construye las imágenes en cada push.

## 6. Copias de seguridad

El servicio `backup` deja cada noche en `./backups` un volcado de la base de datos y un `.tar.gz` de las fotos y PDF,
y borra los de más de `BACKUP_KEEP_DAYS`. Una hora después, el servicio `offsite` los copia fuera del servidor con
rclone (`OFFSITE_REMOTE` y `RCLONE_CONFIG_OFFSITE_*` en `.env.prod`; sirve una Storage Box, S3, B2…) y borra allí
los de más de `OFFSITE_KEEP_DAYS`. El resumen diario avisa si la copia local o la externa se quedan viejas.

Comprobar que la copia externa funciona:

```bash
docker compose -f docker-compose.prod.yml logs offsite --tail 5
docker compose -f docker-compose.prod.yml run --rm --entrypoint rclone offsite ls offsite:hostely
```

**Ensaya la restauración una vez al mes** (en tu PC o en un servidor de pruebas, nunca encima de producción).
Restaurar la base de datos:

```bash
docker compose -f docker-compose.prod.yml exec -T db pg_restore -U hostely -d hostely --clean < backups/db-XXXX.dump
```

## 7. Ensayo en local

Para probar el stack de producción en tu PC sin dominio: copia `.env.prod.example`, pon datos de prueba y añade

```
SITE_ADDRESS=:80
APP_PUBLIC_URL=http://localhost:8088
HTTP_PORT=8088
HTTPS_PORT=8443
SPRING_MAIL_HOST=host.docker.internal
SPRING_MAIL_PORT=1025
SMTP_AUTH=false
SMTP_STARTTLS=false
```

Con Mailpit (`docker compose up -d mail`) verás los correos en http://localhost:8025.

## 8. Simulación de mercado

[`tools/market-sim/simulate.py`](../tools/market-sim/simulate.py) crea hosteleros y distribuidores con su economía
(gasto, margen, coste de visita, presupuesto) y los hace usar el API real: registro con verificación de correo,
necesidades, interés, unlock, compra de packs, resultado. Ver el docstring para lanzarlo.

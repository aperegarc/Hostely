# Checklist legal para publicar Hostely

Esto no sustituye a un abogado. Es la lista de trabajo para un lanzamiento comercial en **España / UE** de un marketplace B2B de hostelería. El código ya deja plantillas en `/legal/aviso`, `/legal/privacidad`, `/legal/terminos` y `/legal/cookies`.

## Antes de abrir a clientes reales

1. Constituir o identificar al titular (SL, autónomo, etc.) con NIF, domicilio y email de contacto.
2. Sustituir todos los `[corchetes]` de las páginas legales.
3. Revisar textos con asesoría RGPD + mercantil (LSSI-CE, LOPDGDD, RGPD).
4. Contratar hosting y correo en la UE o con cláusulas de transferencia (SCC) si el proveedor está fuera.
5. Contrato de encargo del tratamiento (art. 28 RGPD) con hosting, email, y más adelante Stripe.
6. Registro interno de actividades de tratamiento (art. 30 RGPD). No hace falta inscribirlo en la AEPD.
7. Evaluar si hace falta EIPD (evaluación de impacto): perfiles + geolocalización + contacto profesional. Con volumen bajo de Galicia suele no ser obligatoria; documentar la decisión.
8. Canal de derechos: email de privacidad y procedimiento para exportar o borrar cuenta (hoy: admin suspende; falta un autoservicio).
9. Plazos de conservación: cuentas, créditos, reportes, analítica interna.
10. Edad mínima 18 y uso profesional (no consumidor). Conviene dejarlo explícito, como ya está en los términos.
11. Fotos y PDF: el usuario declara que tiene derechos. Conservar esa cláusula.
12. Correo de presentación: solo a conexiones aceptadas; no es marketing masivo a fríos. Aun así, no usar la plataforma como relay de spam (ya hay cupos).
13. Créditos / dinero: hasta que no haya Stripe, no hay obligación de factura de cobro a terceros. En cuanto se cobre: facturación, IVA, condiciones de packs y desistimiento (B2B: el desistimiento de 14 días de consumidores no aplica igual; confirmar con fiscalista).
14. Marca: el nombre Hostely es provisional; registrar marca antes de invertir en publicidad.
15. Seguros: RC profesional / cyber si se guarda PII de muchos negocios.
16. Producción: perfil Spring `prod` (`ALLOW_INSECURE_DEFAULTS=false`, `SPRINGDOC_ENABLED=false`, `JWT_SECRET` aleatorio ≥32 caracteres, `TRUST_FORWARDED_FOR=true` solo detrás de un proxy que ponga `X-Forwarded-For`).
17. Rate limits en el proxy (nginx/Cloudflare) además de los del JVM: varias instancias no comparten el contador en memoria.
18. Copias de seguridad cifradas y política de incidentes (72 h AEPD si hay brecha de datos personales).

## Lo que ya cubre el producto

- Consentimiento RGPD en el alta (`gdpr_consent_at`).
- Minimización: PII del hostelero oculta hasta unlock, y solo si hubo interés.
- Valoraciones sin texto (evita filtrar nombres).
- Límites de subida (imágenes 5 MB, PDF 10 MB) y de correo (50 destinatarios/lote + rate limit).
- Páginas legales enlazadas desde registro y pie (`/legal/aviso`, `/legal/privacidad`, `/legal/terminos`, `/legal/cookies`).
- Inventario real de almacenamiento: `token` y `user` en localStorage (sesión); `hostely.cookieNotice` para no repetir el aviso. El API no pone cookies HTTP.
- Aviso de cookies informativo (técnicas). Google Fonts y teselas de OpenStreetMap son recursos de terceros (pueden ver la IP); no hay Google Analytics ni publicidad.

## Lo que sigue pendiente para “app publicada”

- Autoservicio de baja y exportación de datos.
- DPA firmados con proveedores reales.
- Banner de cookies con opciones aceptar/rechazar si se añade analítica o marketing (hoy solo hay aviso informativo: el almacenamiento es técnico).
- Condiciones de pago y facturas cuando exista Stripe.
- Texto definitivo revisado por un profesional del derecho.

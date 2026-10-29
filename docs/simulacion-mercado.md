# Simulación de mercado (29-10-2026)

Prueba de Hostely con negocios simulados que usan la app real (stack de producción en local, API y correo
reales) y toman decisiones según su economía. Script: [`tools/market-sim/simulate.py`](../tools/market-sim/simulate.py),
semilla 7, 48 hosteleros y 5 distribuidores de las Rías Baixas.

**Las cifras de gasto, margen y probabilidad de cierre son estimaciones, no datos medidos.** Sirven para ver la forma
del negocio y detectar fallos, no para prometer resultados. La beta real sustituye estas hipótesis por datos.

## Hipótesis

| Distribuidor | Categoría | Margen bruto | Coste de una visita | Presupuesto de prueba | Actitud |
|---|---|---|---|---|---|
| Cafés Rías Baixas | Café | 34 % | 30 € | 120 € | Acepta si el valor esperado ≥ 2× el coste |
| Café Atlántico | Café (solo Vigo) | 30 % | 25 € | 60 € | Prudente: ≥ 3× |
| Bebidas do Lérez | Bebidas | 13 % | 45 € | 200 € | Volumen: ≥ 1,5× |
| Mar de Arousa Frescos | Pescado y marisco | 18 % | 40 € | 150 € | ≥ 2× |
| Hixiene Galicia | Limpieza y envases | 32 % | 20 € | 60 € | ≥ 2× |

- Probabilidad base de cerrar un contacto que pidió hablar contigo: 28 %. Sube si es urgente o una apertura, baja si
  solo compara o hay más proveedores en contacto.
- Valor de un cliente = gasto mensual × margen × 10 meses (primer año con algo de abandono).
- Mezcla de hosteleros: la mitad “solo comparando”, 1 de cada 6 urgente.

## Resultado

| Distribuidor | Contactos aceptados | Gasto en créditos | Clientes | Margen primer año | Coste total (créditos + visitas) | ¿Recompra? |
|---|---|---|---|---|---|---|
| Cafés Rías Baixas | 17 | 99 € (Growth) | 3 | 4.828 € | 609 € | Sí |
| Café Atlántico | 8 | 29 € (Starter) | 0 | 0 € | 229 € | **No** |
| Bebidas do Lérez | 18 | 99 € (Growth) | 3 | 3.900 € | 909 € | Sí |
| Mar de Arousa Frescos | 4 | 29 € (Starter) | 2 | 10.800 € | 189 € | Sí |
| Hixiene Galicia | 7 | 29 € (Starter) | 1 | 704 € | 169 € | Sí (justo) |

- Embudo: 52 necesidades → 58 compatibilidades → 56 peticiones de contacto → 54 conexiones aceptadas → 9 clientes (17 %).
- Ingresos de la plataforma: **285 €**. 15 de las 54 conexiones salieron gratis (créditos de bienvenida).
- Ahorro estimado de los hosteleros que cambiaron: 4.289 €/año entre 9 negocios.
- 2 hoteles de Marín no encontraron ningún proveedor.
- 0 errores de la app en todo el recorrido.

## Conclusiones

1. **El distribuidor gana mucho más de lo que paga.** Un cliente nuevo vale entre 700 € y 5.000 € de margen al año;
   el crédito cuesta 2–3 €. El coste real de captar un cliente es la visita (20–45 €), no el crédito.
2. **Hostely cobra poco.** Se queda con ~1 % del valor que genera. Con 1 crédito por contacto, llegar a 3.000 €/mes
   exigiría más de 1.000 conexiones al mes. Propuesta: **precio por calidad del lead**, por ejemplo 1 crédito
   (< 300 €/mes), 2 (300–1.000), 4 (1.000–3.000) y 8 (> 3.000). Ni así cambiaría ninguna decisión de compra de la simulación.
3. **La mala suerte expulsa a los pequeños.** Café Atlántico perdió 8 de 8 y no volvería. Con pocos contactos la
   varianza es enorme. Idea: garantía de arranque (si ninguno de los 5 primeros cierra, se devuelven los créditos).
4. **Faltan proveedores en algunos segmentos** (hoteles en Marín). Antes de captar hosteleros en una zona hay que
   tener distribuidores que la cubran; la invitación al proveedor actual ya existe y hay que empujarla.
5. **El tope de 5 proveedores no se tocó**: los hosteleros pidieron 1–3 contactos. Es una protección, no una fricción.

## Fallos de la app encontrados en la simulación (ya corregidos)

- Registro limitado a 5 cuentas por hora por IP: bloqueaba un día de altas en persona. Ahora 20.
- Mensajes de error en inglés (“Too many requests…”, “Invalid email or password”, etc.). Ahora en español.
- El pack Business salía más caro por crédito que Growth. Ahora 179 € (1,79 €/crédito).

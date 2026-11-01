"""
Hostely market simulation: business personas use the real API, think about money, and decide.

Each hostelero and distributor is a persona with its own numbers (monthly spend, gross margin,
cost of a sales visit, credit budget). Every decision — ask for quotes, spend a credit, buy a pack,
mark a deal won — goes through the running app exactly like a user would, and the reasoning
behind it is written to the report.

The economic figures are estimates for hospitality supply in the Rías Baixas (2026), not
measured data. Change PERSONAS / MARKET below to test other assumptions.

Run inside the production Docker network so every business gets its own client IP:
  docker run --rm --network hostely-prod_default -v "$PWD/tools/market-sim:/sim" \
    -e API=http://api:8080/api/v1 -e MAILPIT=http://host.docker.internal:8025 \
    -e ADMIN_EMAIL=... -e ADMIN_PASSWORD=... python:3.12-alpine python /sim/simulate.py
"""

import json
import os
import random
import re
import time
import urllib.error
import urllib.parse
import urllib.request

API = os.environ.get("API", "http://localhost:8080/api/v1")
MAILPIT = os.environ.get("MAILPIT", "http://localhost:8025")
ADMIN_EMAIL = os.environ["ADMIN_EMAIL"]
ADMIN_PASSWORD = os.environ["ADMIN_PASSWORD"]
SEED = int(os.environ.get("SEED", "2026"))
OUT = os.environ.get("OUT", os.path.join(os.path.dirname(os.path.abspath(__file__)), "out"))
RUN = time.strftime("%m%d%H%M%S")
HUMAN_PAUSE = float(os.environ.get("HUMAN_PAUSE", "7"))

rng = random.Random(SEED)

# Real list prices of the credit packs (€ before IVA).
PACKS = {"Starter": (10, 29.0), "Growth": (50, 99.0), "Business": (100, 199.0)}

# Shared market assumptions (estimates).
MARKET = {
    "base_close_rate": 0.28,  # warm lead that asked for contact
    "urgency": {"NOW": 1.5, "THIS_MONTH": 1.15, "EXPLORING": 0.45, None: 0.9},
    "reason": {"NEW_OPENING": 1.5, "SERVICE": 1.3, "PRICE": 0.85, "MORE_OPTIONS": 0.7, "OTHER": 0.9, None: 0.9},
    "competition_penalty": 0.35,  # each extra provider in contact
    "first_year_months": 10,  # months billed in year one after onboarding and some churn
    # What a hostelero gains a year by switching, as a share of that spend (price hunters save more).
    "switch_saving": {"PRICE": 0.08, "SERVICE": 0.03, "NEW_OPENING": 0.05, "MORE_OPTIONS": 0.04},
    "spend_eur": {"UNDER_300": 220, "FROM_300_TO_1000": 600, "FROM_1000_TO_3000": 1800, "OVER_3000": 4200, None: 700},
}

RIAS_BAIXAS = [[-8.95, 42.15], [-8.55, 42.15], [-8.55, 42.50], [-8.95, 42.50], [-8.95, 42.15]]
VIGO_ONLY = [[-8.82, 42.18], [-8.65, 42.18], [-8.65, 42.27], [-8.82, 42.27], [-8.82, 42.18]]

DISTRIBUTORS = [
    {
        "key": "cafes_rias", "company": "Cafés Rías Baixas", "contact": "Brais Otero", "categories": ["CAFES_INFUSIONES"],
        "types": ["BAR", "CAFETERIA", "RESTAURANTE", "PASTELERIA"], "zone": RIAS_BAIXAS,
        "margin": 0.34, "visit_cost": 30, "min_ev_multiple": 2.0, "budget_eur": 120,
        "voice": "Tostador familiar. Cada bar que gano me deja ~35 % de margen y suele quedarse años.",
    },
    {
        "key": "cafe_atlantico", "company": "Café Atlántico Distribución", "contact": "Sabela Rial", "categories": ["CAFES_INFUSIONES"],
        "types": ["BAR", "CAFETERIA", "HOTEL"], "zone": VIGO_ONLY,
        "margin": 0.30, "visit_cost": 25, "min_ev_multiple": 3.0, "budget_eur": 60,
        "voice": "Soy pequeña y prudente: solo pago contactos que de verdad pueden cambiar de café.",
    },
    {
        "key": "bebidas_lerez", "company": "Bebidas do Lérez", "contact": "Xosé Lema", "categories": ["BEBIDAS"],
        "types": ["BAR", "RESTAURANTE", "PUB", "DISCOTECA", "HOTEL"], "zone": RIAS_BAIXAS,
        "margin": 0.13, "visit_cost": 45, "min_ev_multiple": 1.5, "budget_eur": 200,
        "voice": "Margen bajo pero volumen alto. Muchos bares están atados a una cervecera; busco los que no.",
    },
    {
        "key": "frescos_arousa", "company": "Mar de Arousa Frescos", "contact": "Antía Fariña", "categories": ["FRESCOS"],
        "types": ["RESTAURANTE", "HOTEL", "CATERING"], "zone": RIAS_BAIXAS,
        "margin": 0.18, "visit_cost": 40, "min_ev_multiple": 2.0, "budget_eur": 150,
        "voice": "Pescado y marisco del día. Un restaurante grande me compra miles al mes.",
    },
    {
        "key": "hixiene", "company": "Hixiene Galicia", "contact": "Iago Pazos", "categories": ["LIMPIEZA", "ENVASES"],
        "types": ["BAR", "CAFETERIA", "RESTAURANTE", "COMIDA_RAPIDA", "HOTEL"], "zone": RIAS_BAIXAS,
        "margin": 0.32, "visit_cost": 20, "min_ev_multiple": 2.0, "budget_eur": 60,
        "voice": "Tickets pequeños, pero recurrentes y sin competencia de exclusivas.",
    },
]

# How each distributor delivers: what a hostelero compares before knowing who it is.
DELIVERY_TERMS = {
    "cafes_rias": {"deliveryDays": ["MONDAY", "THURSDAY"], "minOrderEuros": 60, "leadTime": "NEXT_DAY"},
    "cafe_atlantico": {"deliveryDays": ["WEDNESDAY"], "minOrderEuros": 0, "leadTime": "WEEKLY"},
    "bebidas_lerez": {"deliveryDays": ["MONDAY", "WEDNESDAY", "FRIDAY"], "minOrderEuros": 150, "leadTime": "NEXT_DAY"},
    "frescos_arousa": {"deliveryDays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"],
                       "minOrderEuros": 100, "leadTime": "SAME_DAY"},
    "hixiene": {"deliveryDays": ["TUESDAY"], "minOrderEuros": 0, "leadTime": "TWO_THREE_DAYS"},
}

# Typical order per delivery for a need, by category and spend band: (amount, unit, frequency).
def order_volume(code, spend):
    big = spend in ("FROM_1000_TO_3000", "OVER_3000")
    if code == "BEBIDAS":
        return (30 if big else 10, "BOXES", "TWICE_WEEK" if big else "WEEKLY")
    if code == "CAFES_INFUSIONES":
        return (12 if big else 5, "KG", "WEEKLY")
    if code == "FRESCOS":
        return (40 if big else 15, "KG", "DAILY" if big else "TWICE_WEEK")
    return (20 if big else 6, "UNITS", "BIWEEKLY")


HOSTELEROS = [
    {
        "key": "peirao", "name": "Bar O Peirao", "type": "BAR", "city": "Vigo", "lat": 42.2406, "lng": -8.7207,
        "quotes": 2, "voice": "Abro a las 7. El café es el 40 % de mi caja de mañana y el proveedor sube precios cada año.",
        "needs": [("CAFES_INFUSIONES", "Café en grano para barra", "THIS_MONTH", "FROM_300_TO_1000", "PRICE")],
    },
    {
        "key": "lareira", "name": "Restaurante A Lareira", "type": "RESTAURANTE", "city": "Pontevedra", "lat": 42.4317, "lng": -8.6446,
        "quotes": 3, "voice": "80 cubiertos. Mi pescadero falla dos de cada diez repartos y no puedo quedarme sin rodaballo un sábado.",
        "needs": [
            ("FRESCOS", "Pescado y marisco fresco a diario", "NOW", "OVER_3000", "SERVICE"),
            ("BEBIDAS", "Vino y refrescos para sala", "EXPLORING", "FROM_1000_TO_3000", "MORE_OPTIONS"),
        ],
    },
    {
        "key": "tapas_nova", "name": "Tapería Nova", "type": "BAR", "city": "Pontevedra", "lat": 42.4330, "lng": -8.6470,
        "quotes": 3, "voice": "Abrimos en tres semanas. No tengo proveedores de nada y no tengo tiempo para buscarlos.",
        "needs": [
            ("BEBIDAS", "Bebidas para apertura", "NOW", "FROM_1000_TO_3000", "NEW_OPENING"),
            ("CAFES_INFUSIONES", "Café para la apertura", "NOW", "FROM_300_TO_1000", "NEW_OPENING"),
            ("LIMPIEZA", "Limpieza y desechables", "NOW", "UNDER_300", "NEW_OPENING"),
        ],
    },
    {
        "key": "cafeteria_alameda", "name": "Cafetería Alameda", "type": "CAFETERIA", "city": "Pontevedra", "lat": 42.4290, "lng": -8.6500,
        "quotes": 6, "voice": "Quiero comparar todo lo que haya. Pediré presupuesto a todos los que salgan.",
        "needs": [("CAFES_INFUSIONES", "Café e infusiones", "EXPLORING", "UNDER_300", "MORE_OPTIONS")],
    },
    {
        "key": "hotel_ria", "name": "Hotel Ría de Vigo", "type": "HOTEL", "city": "Vigo", "lat": 42.2370, "lng": -8.7150,
        "quotes": 2, "voice": "Compras centralizadas. Me interesa limpieza con ficha técnica y factura mensual.",
        "needs": [
            ("LIMPIEZA", "Productos de limpieza e higiene", "THIS_MONTH", "FROM_1000_TO_3000", "PRICE"),
            ("CAFES_INFUSIONES", "Café para desayunos", "THIS_MONTH", "FROM_300_TO_1000", "SERVICE"),
        ],
    },
    {
        "key": "pub_marin", "name": "Pub Lúa", "type": "PUB", "city": "Marín", "lat": 42.3910, "lng": -8.7020,
        "quotes": 2, "voice": "Estoy atado a una cervecera, pero el resto de bebidas lo podría cambiar si me sale mejor.",
        "needs": [("BEBIDAS", "Destilados y refrescos", "EXPLORING", "FROM_300_TO_1000", "PRICE")],
    },
    {
        "key": "marisqueria_cangas", "name": "Marisquería O Bordo", "type": "RESTAURANTE", "city": "Cangas", "lat": 42.2640, "lng": -8.7830,
        "quotes": 2, "voice": "Temporada alta en verano. Busco marisco de confianza para todo el año.",
        "needs": [("FRESCOS", "Marisco vivo y pescado", "THIS_MONTH", "OVER_3000", "SERVICE")],
    },
    {
        "key": "burger_vigo", "name": "Smash Vigo", "type": "COMIDA_RAPIDA", "city": "Vigo", "lat": 42.2330, "lng": -8.7260,
        "quotes": 2, "voice": "Gasto mucho en envases. Si alguien me baja un 10 % lo cambio mañana.",
        "needs": [("LIMPIEZA", "Envases y limpieza", "NOW", "FROM_300_TO_1000", "PRICE")],
    },
]


TOWNS = [("Vigo", 42.2406, -8.7207), ("Pontevedra", 42.4317, -8.6446), ("Marín", 42.3910, -8.7020),
         ("Cangas", 42.2640, -8.7830), ("Redondela", 42.2833, -8.6098), ("Sanxenxo", 42.4010, -8.8070)]
EXTRA_PROFILES = [
    # (type, category, weight) — what a typical bar in the area would look for
    ("BAR", "CAFES_INFUSIONES", 4), ("BAR", "BEBIDAS", 4), ("CAFETERIA", "CAFES_INFUSIONES", 3),
    ("RESTAURANTE", "FRESCOS", 3), ("RESTAURANTE", "BEBIDAS", 2), ("RESTAURANTE", "LIMPIEZA", 1),
    ("COMIDA_RAPIDA", "LIMPIEZA", 1), ("HOTEL", "CAFES_INFUSIONES", 1),
]
URGENCY_MIX = [("NOW", 2), ("THIS_MONTH", 3), ("EXPLORING", 5), (None, 2)]
REASON_MIX = [("PRICE", 5), ("SERVICE", 3), ("MORE_OPTIONS", 3), ("NEW_OPENING", 1), (None, 2)]
SPEND_BY_TYPE = {
    "BAR": [("UNDER_300", 3), ("FROM_300_TO_1000", 5), ("FROM_1000_TO_3000", 2)],
    "CAFETERIA": [("UNDER_300", 4), ("FROM_300_TO_1000", 5), ("FROM_1000_TO_3000", 1)],
    "RESTAURANTE": [("FROM_300_TO_1000", 2), ("FROM_1000_TO_3000", 5), ("OVER_3000", 3)],
    "COMIDA_RAPIDA": [("FROM_300_TO_1000", 6), ("FROM_1000_TO_3000", 4)],
    "HOTEL": [("FROM_300_TO_1000", 3), ("FROM_1000_TO_3000", 5), ("OVER_3000", 2)],
}


# Small categories: a restaurant's total purchases are large, its cleaning or coffee bill is not.
SPEND_BY_CATEGORY = {
    "LIMPIEZA": [("UNDER_300", 6), ("FROM_300_TO_1000", 4)],
    "CAFES_INFUSIONES": [("UNDER_300", 4), ("FROM_300_TO_1000", 5), ("FROM_1000_TO_3000", 1)],
}


def pick(options):
    return rng.choices([o[0] for o in options], weights=[o[1] for o in options])[0]


def extra_hosteleros(count):
    """Typical businesses joining after launch: most are only comparing, few are urgent."""
    people = []
    for i in range(count):
        kind, category, _w = rng.choices(EXTRA_PROFILES, weights=[p[2] for p in EXTRA_PROFILES])[0]
        town, lat, lng = rng.choice(TOWNS)
        people.append({
            "key": f"extra{i:02d}", "name": f"{kind.title().replace('_', ' ')} {town} {i + 1}", "type": kind, "city": town,
            "lat": lat + rng.uniform(-0.01, 0.01), "lng": lng + rng.uniform(-0.01, 0.01), "quotes": rng.choice([1, 2, 2, 3]),
            "voice": "Negocio típico de la zona.",
            "needs": [(category, "Busco proveedor", pick(URGENCY_MIX), pick(SPEND_BY_CATEGORY.get(category, SPEND_BY_TYPE[kind])),
                       pick(REASON_MIX))],
        })
    return people


HOSTELEROS += extra_hosteleros(int(os.environ.get("EXTRA_HOSTELEROS", "0")))


class Api:
    def __init__(self, ip):
        self.ip = ip
        self.token = None

    def call(self, method, path, body=None):
        data = json.dumps(body).encode() if body is not None else None
        req = urllib.request.Request(API + path, data=data, method=method)
        req.add_header("X-Forwarded-For", self.ip)
        if data is not None:
            req.add_header("Content-Type", "application/json")
        if self.token:
            req.add_header("Authorization", "Bearer " + self.token)
        try:
            with urllib.request.urlopen(req, timeout=30) as res:
                raw = res.read()
                return res.status, (json.loads(raw) if raw else None)
        except urllib.error.HTTPError as err:
            raw = err.read()
            try:
                return err.code, json.loads(raw)
            except ValueError:
                return err.code, {"raw": raw.decode(errors="replace")}

    def ok(self, method, path, body=None):
        status, payload = self.call(method, path, body)
        if status >= 400:
            raise RuntimeError(f"{method} {path} -> {status} {payload}")
        return payload


def verification_token(email):
    query = urllib.parse.quote(f'to:"{email}"')
    for _ in range(20):
        with urllib.request.urlopen(f"{MAILPIT}/api/v1/search?query={query}") as res:
            found = json.loads(res.read())
        for message in found.get("messages", []):
            with urllib.request.urlopen(f"{MAILPIT}/api/v1/message/{message['ID']}") as res:
                text = json.loads(res.read()).get("Text", "")
            match = re.search(r"/verify\?token=([A-Za-z0-9_\-]+)", text)
            if match:
                return match.group(1)
        time.sleep(0.5)
    raise RuntimeError(f"no verification mail for {email}")


def sign_up(api, email, role):
    api.ok("POST", "/auth/register", {"email": email, "password": "Simulacion-2026!", "role": role, "gdprConsent": True})
    session = api.ok("POST", "/auth/verify-email", {"token": verification_token(email)})
    api.token = session["token"]


def euros(value):
    return f"{value:,.0f} €".replace(",", ".")


log = []


def say(who, text):
    log.append((who, text))
    print(f"[{who}] {text}")


def main():
    stats = {"errors": []}
    admin = Api("10.9.0.1")
    admin.token = admin.ok("POST", "/auth/login", {"email": ADMIN_EMAIL, "password": ADMIN_PASSWORD})["token"]
    categories = {c["code"]: c["id"] for c in admin.ok("GET", "/catalog/categories")}
    types = {t["code"]: t["id"] for t in admin.ok("GET", "/catalog/establishment-types")}

    # --- Distributors set up their shop window and zones ---------------------------------------
    for i, d in enumerate(DISTRIBUTORS):
        d["api"] = Api(f"10.9.1.{i + 10}")
        d["email"] = f"{d['key']}.{RUN}@sim.hostely.test"
        sign_up(d["api"], d["email"], "DISTRIBUTOR")
        profile = d["api"].ok("PUT", "/distributors/me", {
            "companyName": d["company"], "contactName": d["contact"], "phone": f"986{rng.randint(100000, 999999)}",
            "email": d["email"], "city": "Pontevedra", "province": "Pontevedra", "acceptingOpportunities": True,
            "categoryIds": [categories[c] for c in d["categories"]], "establishmentTypeIds": [types[t] for t in d["types"]],
            "commercialDescription": d["voice"],
            **DELIVERY_TERMS.get(d["key"], {}),
        })
        d["id"] = profile["id"]
        d["api"].ok("POST", "/distributor/coverage", {
            "name": "Zona principal", "polygon": {"type": "Polygon", "coordinates": [d["zone"]]},
            "categoryIds": [categories[c] for c in d["categories"]],
        })
        wallet = d["api"].ok("GET", "/credits")
        d.update(balance=wallet["balance"], spent_eur=0.0, credits_bought=0, credits_used=0, packs=[],
                 unlocked=[], won=[], lost=[], skipped=[], visits=0)
        say(d["company"], f"Alta hecha. {d['voice']} Saldo inicial: {wallet['balance']} créditos de bienvenida.")

    # --- Hosteleros create their profile and publish qualified needs ---------------------------
    for i, h in enumerate(HOSTELEROS):
        h["api"] = Api(f"10.9.2.{i + 10}")
        h["email"] = f"{h['key']}.{RUN}@sim.hostely.test"
        sign_up(h["api"], h["email"], "HOSTELER")
        h["api"].ok("PUT", "/hostelries/me", {
            "tradeName": h["name"], "establishmentTypeId": types[h["type"]], "latitude": h["lat"], "longitude": h["lng"],
            "city": h["city"], "province": "Pontevedra", "contactName": "Persona de contacto",
            "phone": f"6{rng.randint(10000000, 99999999)}", "email": h["email"], "bio": h["voice"][:280],
        })
        h["needs_ids"] = []
        for code, title, urgency, spend, reason in h["needs"]:
            amount, unit, frequency = order_volume(code, spend)
            need = h["api"].ok("POST", "/needs", {"categoryId": categories[code], "title": title, "urgency": urgency,
                                                  "monthlySpend": spend, "switchReason": reason,
                                                  "volumeAmount": amount, "volumeUnit": unit,
                                                  "deliveryFrequency": frequency})
            h["api"].ok("POST", f"/needs/{need['id']}/activate")
            h["needs_ids"].append(need["id"])
        say(h["name"], f"{h['voice']} Publico {len(h['needs'])} necesidad(es).")

    # --- Hosteleros look at who matches and ask for contact -----------------------------------
    for h in HOSTELEROS:
        matches = h["api"].ok("GET", "/hostelries/me/matches")
        h["matches"] = len(matches)
        if not matches:
            say(h["name"], "No me sale ningún proveedor. Me sentiría estafado si no me avisan.")
            continue
        rng.shuffle(matches)
        asked, blocked = 0, 0
        for m in matches[: h["quotes"]]:
            status, body = h["api"].call("POST", f"/hostelries/me/matches/{m['id']}/interest")
            if status < 400:
                asked += 1
            elif body.get("code") in ("INTEREST_LIMIT_REACHED", "NEED_INTEREST_LIMIT_REACHED"):
                blocked += 1
            else:
                stats["errors"].append(f"interest {h['name']}: {status} {body}")
        names = ", ".join(m["distributor"].get("companyName") or m["distributor"].get("alias", "?") for m in matches)
        text = f"Me salen {len(matches)} proveedores ({names}). Pido contacto a {asked}."
        if blocked:
            text += f" La app no me deja pedir a {blocked} más: tope de proveedores por necesidad."
        say(h["name"], text)
        h["asked"] = asked

    # --- Distributors weigh each lead: expected value vs. credit + visit cost -----------------
    savings = {}
    for d in DISTRIBUTORS:
        opportunities = d["api"].ok("GET", "/distributor/opportunities")
        interested = [o for o in opportunities if o["hosteleroInterested"] and not o["unlocked"]]
        say(d["company"], f"Veo {len(opportunities)} oportunidades, {len(interested)} con el hostelero pidiendo contacto.")
        # Best leads first: a distributor reads the qualifiers before paying.
        scored = []
        for o in interested:
            need = next((n for n in o["needs"] if n["category"]["code"] in d["categories"]), o["needs"][0])
            monthly = MARKET["spend_eur"][need.get("monthlySpend")]
            others = o.get("otherProviders") or 0
            p = (MARKET["base_close_rate"] * MARKET["urgency"][need.get("urgency")] * MARKET["reason"][need.get("switchReason")]
                 / (1 + MARKET["competition_penalty"] * others))
            p = min(p, 0.85)
            value = p * monthly * d["margin"] * MARKET["first_year_months"]
            scored.append((value, p, monthly, others, need, o))
        scored.sort(key=lambda s: s[0], reverse=True)

        for value, p, monthly, others, need, o in scored:
            credit_eur = PACKS["Starter"][1] / PACKS["Starter"][0]
            cost = credit_eur + d["visit_cost"]
            where = f"{o['establishmentType']['name']} en {o['city']}"
            label = (f"{where}: {need.get('urgency') or 'sin urgencia'}, ~{euros(monthly)}/mes, "
                     f"motivo {need.get('switchReason') or 'no indicado'}, {others} competidor(es)")
            if value < cost * d["min_ev_multiple"]:
                d["skipped"].append(label)
                say(d["company"], f"Paso de {label}. Espero ganar {euros(value)} el primer año y me cuesta "
                                   f"{euros(cost)} entre crédito y visita: no me compensa.")
                continue
            if d["balance"] < 1:
                # Buy for the requests actually waiting, not for a hypothetical pipeline.
                waiting = len(scored) - len(d["unlocked"]) - len(d["skipped"])
                pack = "Growth" if waiting > 12 and d["budget_eur"] - d["spent_eur"] >= 99 else "Starter"
                credits, price = PACKS[pack]
                if d["spent_eur"] + price > d["budget_eur"]:
                    d["skipped"].append(label + " (sin presupuesto)")
                    say(d["company"], f"Me quedé sin presupuesto de prueba ({euros(d['budget_eur'])}). No compro más hasta ver resultados.")
                    break
                admin.ok("POST", "/admin/credits/grant", {"distributorId": d["id"], "amount": credits,
                                                         "reason": f"Simulación: compra pack {pack} ({price:.0f} € + IVA)"})
                d["balance"] += credits
                d["spent_eur"] += price
                d["credits_bought"] += credits
                d["packs"].append(pack)
                say(d["company"], f"Compro el pack {pack}: {credits} créditos por {euros(price)} + IVA.")
            time.sleep(HUMAN_PAUSE)  # a person reads the request before paying
            status, body = d["api"].call("POST", f"/leads/{o['id']}/unlock")
            if status >= 400:
                stats["errors"].append(f"unlock {d['company']}: {status} {body}")
                say(d["company"], f"No pude aceptar {label}: {body.get('message')}")
                continue
            d["balance"] -= 1
            d["credits_used"] += 1
            d["visits"] += 1
            d["unlocked"].append((label, p, monthly))
            say(d["company"], f"Acepto {label}. Probabilidad estimada de cerrar {p:.0%}, valor esperado {euros(value)}.")
            d["api"].call("POST", f"/distributor/opportunities/{o['id']}/introduce")

            # Reality: the deal closes with the true probability (same model plus noise).
            closes = rng.random() < min(0.95, max(0.02, p * rng.uniform(0.7, 1.3)))
            outcome = "WON" if closes else "LOST"
            d["api"].ok("POST", f"/distributor/opportunities/{o['id']}/outcome", {"outcome": outcome})
            d["api"].call("POST", f"/distributor/opportunities/{o['id']}/rating", {"score": rng.choice([4, 5]) if closes else rng.choice([2, 3, 4])})
            if closes:
                d["won"].append((label, monthly))
                business = (body.get("contact") or {}).get("tradeName") or where
                rate = MARKET["switch_saving"].get(need.get("switchReason"), 0.03)
                savings[business] = savings.get(business, 0) + monthly * rate * 12
                say(d["company"], f"Cerrado: {where} es cliente. ~{euros(monthly * d['margin'])}/mes de margen.")
            else:
                d["lost"].append(label)
                say(d["company"], f"Visité {where} y no salió.")

    # --- Results --------------------------------------------------------------------------------
    funnel = admin.ok("GET", "/admin/funnel")
    results = []
    for d in DISTRIBUTORS:
        margin_year = sum(m * d["margin"] * MARKET["first_year_months"] for _l, m in d["won"])
        cost = d["spent_eur"] + d["visits"] * d["visit_cost"]
        welcome_used = min(d["credits_used"], 3)
        roi = (margin_year - cost) / cost if cost else None
        rebuy = margin_year > 3 * max(d["spent_eur"], 29)
        results.append({
            "company": d["company"], "credits_used": d["credits_used"], "welcome_used": welcome_used,
            "packs": d["packs"], "spent_eur": d["spent_eur"], "visits": d["visits"], "won": len(d["won"]),
            "lost": len(d["lost"]), "skipped": len(d["skipped"]), "margin_first_year": round(margin_year),
            "total_cost": round(cost), "roi": None if roi is None else round(roi, 2), "would_rebuy": rebuy,
        })
        verdict = "Volvería a comprar créditos." if rebuy else "No veo retorno suficiente: no recompro."
        say(d["company"], f"Balance: {len(d['won'])} cliente(s) ganado(s), {euros(margin_year)} de margen el primer año, "
                          f"{euros(d['spent_eur'])} en créditos y {d['visits']} visitas. {verdict}")

    platform_revenue = sum(r["spent_eur"] for r in results)
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, f"result-{RUN}.json"), "w", encoding="utf-8") as fh:
        json.dump({"run": RUN, "seed": SEED, "market": {k: v for k, v in MARKET.items()}, "funnel": funnel,
                   "distributors": results, "platform_revenue_eur": platform_revenue,
                   "hostelero_savings_eur": {k: round(v) for k, v in savings.items()},
                   "hosteleros": [{"name": h["name"], "matches": h.get("matches", 0), "asked": h.get("asked", 0)} for h in HOSTELEROS],
                   "log": log, "errors": stats["errors"]}, fh, ensure_ascii=False, indent=2, default=str)
    print(json.dumps({"funnel": funnel, "revenue": platform_revenue, "errors": stats["errors"]}, ensure_ascii=False))


if __name__ == "__main__":
    main()

import { useLayoutEffect, useRef, useState, type ReactNode } from "react";
import { BrandMark } from "../components/BrandMark";
import { Icon } from "../components/Icon";
import { RatingMini, RatingView } from "../components/RatingStars";
import {
  Badge,
  Card,
  CategoryChip,
  EmptyState,
  Field,
  Page,
  PrimaryButton,
  SectionTitle,
  inputClass,
} from "../components/ui";

type StepId =
  | "login"
  | "h-home"
  | "h-needs"
  | "h-promo"
  | "h-match"
  | "h-wait"
  | "d-home"
  | "d-opps"
  | "d-detail"
  | "d-contact"
  | "d-ads";

const ORDER: StepId[] = [
  "login",
  "h-home",
  "h-needs",
  "h-promo",
  "h-match",
  "h-wait",
  "d-home",
  "d-opps",
  "d-detail",
  "d-contact",
  "d-ads",
];

const COPY: Record<StepId, { kicker: string; title: string; hint: string }> = {
  login: {
    kicker: "Acceso",
    title: "Entra como hostelero",
    hint: "Desplaza para reproducir",
  },
  "h-home": {
    kicker: "Inicio hostelero",
    title: "Aún no hay demanda publicada",
    hint: "Desplaza para reproducir",
  },
  "h-needs": {
    kicker: "Necesidades",
    title: "Di qué te falta",
    hint: "Desplaza para reproducir",
  },
  "h-promo": {
    kicker: "En tu zona",
    title: "Ves la oferta, no el teléfono",
    hint: "Desplaza para reproducir",
  },
  "h-match": {
    kicker: "Proveedor",
    title: "El interés lo pides tú",
    hint: "Desplaza para reproducir",
  },
  "h-wait": {
    kicker: "Espera",
    title: "Contacto aún oculto",
    hint: "Desplaza para reproducir",
  },
  "d-home": {
    kicker: "Inicio distribuidor",
    title: "Una solicitud cualificada",
    hint: "Desplaza para reproducir",
  },
  "d-opps": {
    kicker: "Oportunidades",
    title: "Privado: sin nombre ni teléfono",
    hint: "Desplaza para reproducir",
  },
  "d-detail": {
    kicker: "Detalle",
    title: "Vitrina activa: la conexión sale a 0",
    hint: "Desplaza para reproducir",
  },
  "d-contact": {
    kicker: "Conectados",
    title: "Ahora sí: teléfono y email",
    hint: "Desplaza para reproducir",
  },
  "d-ads": {
    kicker: "Vitrina",
    title: "10 créditos, 7 días, conexiones incluidas",
    hint: "Fin del recorrido",
  },
};

type Point = { x: number; y: number };
type HitId = StepId | "start";
type Beat = { screen: StepId; click: number; fromId: HitId; toId: HitId; move: number };

const REST: Point = { x: 50, y: 42 };
const START: Point = { x: 52, y: 48 };
const TIP_X = 5;
const TIP_Y = 3;

function smoothstep(u: number) {
  const x = Math.min(1, Math.max(0, u));
  return x * x * (3 - 2 * x);
}

function sampleBeat(progress: number): Beat {
  const n = ORDER.length - 1;
  const slotSize = 1 / n;
  const p = Math.min(1, Math.max(0, progress));
  if (p >= 1 - 1e-6) {
    return { screen: "d-ads", click: 0, fromId: "d-contact", toId: "d-ads", move: 1 };
  }
  const i = Math.min(n - 1, Math.floor(p / slotSize + 1e-9));
  const local = (p - i * slotSize) / slotSize;
  const current = ORDER[i];
  const next = ORDER[i + 1];
  const prev: HitId = i === 0 ? "start" : ORDER[i - 1];

  if (local < 0.4) {
    return { screen: current, click: 0, fromId: prev, toId: current, move: smoothstep(local / 0.4) };
  }
  if (local < 0.48) {
    return { screen: current, click: 0, fromId: current, toId: current, move: 1 };
  }
  if (local < 0.56) {
    const u = (local - 0.48) / 0.08;
    const click = u < 0.5 ? u * 2 : (1 - u) * 2;
    return { screen: current, click, fromId: current, toId: current, move: 1 };
  }
  return { screen: next, click: 0, fromId: current, toId: current, move: 1 };
}

function readHit(viewport: HTMLElement): Point | null {
  const box = viewport.getBoundingClientRect();
  if (box.width < 8 || box.height < 8) return null;
  const host = viewport.querySelector("[data-demo-hit]");
  const el = (host?.querySelector("button") as HTMLElement | null) ?? (host as HTMLElement | null);
  if (!el) return REST;
  const first = el.getBoundingClientRect();
  const pad = 16;
  if (first.bottom > box.bottom - pad) {
    viewport.scrollTop += first.bottom - box.bottom + pad;
  } else if (first.top < box.top + pad) {
    viewport.scrollTop -= box.top + pad - first.top;
  }
  const box2 = viewport.getBoundingClientRect();
  const r = el.getBoundingClientRect();
  if (r.width < 4 || r.height < 4) return REST;
  return {
    x: ((r.left + r.width / 2 - box2.left) / box2.width) * 100,
    y: ((r.top + r.height / 2 - box2.top) / box2.height) * 100,
  };
}

export function DemoApp({ progress }: { progress: number }) {
  const beat = sampleBeat(progress);
  const step = beat.screen;
  const meta = COPY[step];
  const index = ORDER.indexOf(step);
  const clicking = beat.click > 0.45;
  const viewportRef = useRef<HTMLDivElement>(null);
  const hitsRef = useRef<Partial<Record<HitId, Point>>>({ start: START, "d-ads": REST });
  const [hits, setHits] = useState<Partial<Record<HitId, Point>>>(hitsRef.current);

  useLayoutEffect(() => {
    const viewport = viewportRef.current;
    if (!viewport) return;

    const capture = () => {
      const point = readHit(viewport);
      if (!point) return;
      const prev = hitsRef.current[step];
      if (prev && Math.abs(prev.x - point.x) < 0.15 && Math.abs(prev.y - point.y) < 0.15) return;
      hitsRef.current = { ...hitsRef.current, [step]: point };
      setHits(hitsRef.current);
    };

    viewport.scrollTop = 0;

    capture();
    const frame = requestAnimationFrame(capture);
    const observer = new ResizeObserver(capture);
    observer.observe(viewport);
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
    };
  }, [step]);

  const from = hits[beat.fromId] ?? START;
  const to = hits[beat.toId] ?? from;
  const x = from.x + (to.x - from.x) * beat.move;
  const y = from.y + (to.y - from.y) * beat.move;

  return (
    <div className="pointer-events-none flex h-full min-h-0 flex-col overflow-hidden rounded-2xl border border-line bg-surface shadow-soft">
      <div className="flex shrink-0 items-center justify-between gap-3 border-b border-line px-4 py-2.5">
        <div className="flex items-center gap-2">
          <span className="flex gap-1.5">
            <span className="h-2.5 w-2.5 rounded-full bg-line" />
            <span className="h-2.5 w-2.5 rounded-full bg-line" />
            <span className="h-2.5 w-2.5 rounded-full bg-line" />
          </span>
          <span className="hidden text-xs text-muted sm:inline">app.hostely.local</span>
        </div>
        <p className="text-xs font-semibold text-primary">{meta.hint}</p>
        <span className="text-xs text-muted">{index + 1}/{ORDER.length}</span>
      </div>
      <div ref={viewportRef} className="relative min-h-0 flex-1 overflow-hidden bg-paper">
        <div className="min-h-full">
          {step === "login" && <LoginScreen lit={clicking} />}
          {step === "h-home" && <HostelerHome empty lit={clicking} />}
          {step === "h-needs" && <NeedsScreen lit={clicking} />}
          {step === "h-promo" && <HostelerHome lit={clicking} />}
          {step === "h-match" && <MatchScreen interested={false} lit={clicking} />}
          {step === "h-wait" && <MatchScreen interested lit={clicking} />}
          {step === "d-home" && <DistributorHome lit={clicking} />}
          {step === "d-opps" && <OppsScreen lit={clicking} />}
          {step === "d-detail" && <OppDetailScreen unlocked={false} lit={clicking} />}
          {step === "d-contact" && <OppDetailScreen unlocked lit={clicking} />}
          {step === "d-ads" && <AdsScreen />}
        </div>
        <Mouse x={x} y={y} click={beat.click} />
      </div>
      <div className="shrink-0 border-t border-line bg-surface px-4 py-3">
        <div className="mb-2 h-1 overflow-hidden rounded-full bg-surface-container">
          <div className="h-full bg-primary" style={{ width: `${Math.round(progress * 100)}%` }} />
        </div>
        <p className="text-xs font-semibold uppercase tracking-wider text-primary">{meta.kicker}</p>
        <p className="font-serif text-lg font-semibold">{meta.title}</p>
      </div>
    </div>
  );
}

function Mouse({ x, y, click }: { x: number; y: number; click: number }) {
  const scale = 1 - click * 0.12;
  return (
    <div
      className="absolute z-30 will-change-transform"
      style={{
        left: `${x}%`,
        top: `${y}%`,
        transform: `translate(-${TIP_X}px, -${TIP_Y}px) scale(${scale})`,
        transformOrigin: `${TIP_X}px ${TIP_Y}px`,
      }}
    >
      <span
        className="pointer-events-none absolute rounded-full bg-primary/30"
        style={{
          left: TIP_X,
          top: TIP_Y,
          width: 36,
          height: 36,
          opacity: click,
          transform: `translate(-50%, -50%) scale(${0.45 + click})`,
        }}
      />
      <svg width="28" height="28" viewBox="0 0 24 24" aria-hidden>
        <path
          d="M4.2 2.6 19.4 13.4l-7.1.6-2.6 8.2z"
          fill="#1c1917"
          stroke="#fffdf8"
          strokeLinejoin="round"
          strokeWidth="1.4"
        />
      </svg>
    </div>
  );
}

function Hotspot({ children, lit, fill }: { children: ReactNode; lit?: boolean; fill?: boolean }) {
  return (
    <span
      data-demo-hit
      className={`relative inline-flex max-w-full rounded-xl ${fill ? "w-full" : "w-fit"} ${lit ? "demo-hotspot" : ""}`}
    >
      {children}
    </span>
  );
}

function LoginScreen({ lit }: { lit?: boolean }) {
  return (
    <div className="flex min-h-full flex-col bg-paper md:flex-row">
      <div className="hidden flex-1 flex-col justify-center px-10 py-8 md:flex">
        <BrandMark className="h-12 w-auto max-w-[16rem] object-contain object-left" />
        <div className="mt-4 h-1 w-12 rounded-full bg-primary" />
        <h2 className="mt-10 max-w-lg font-serif text-2xl font-semibold">
          La herramienta definitiva para el profesional de la hostelería en Galicia.
        </h2>
        <ul className="mt-8 flex max-w-lg flex-col gap-6 text-sm">
          <li className="flex gap-3">
            <Icon name="check_circle" filled className="text-primary" />
            <span><strong>Hostelero gratis.</strong> Directorio de tu zona, sin comisiones.</span>
          </li>
          <li className="flex gap-3">
            <Icon name="handshake" filled className="text-primary" />
            <span><strong>Distribuidor paga por contacto real.</strong> Un crédito cuando ya hay interés.</span>
          </li>
        </ul>
      </div>
      <div className="flex flex-1 items-center justify-center px-6 py-8">
        <div className="w-full max-w-[420px] rounded-xl border border-line bg-surface p-8 shadow-soft">
          <div className="mb-8 text-center">
            <h2 className="mb-2 font-serif text-xl font-semibold text-primary">Acceso al Portal</h2>
            <p className="text-sm text-muted">Introduce tus credenciales para continuar.</p>
          </div>
          <div className="grid gap-4">
            <Field label="Correo electrónico">
              <div className="relative">
                <Icon name="mail" className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-xl text-muted" />
                <input className={`${inputClass} pl-10`} readOnly value="ana@barria.example" />
              </div>
            </Field>
            <Field label="Contraseña">
              <div className="relative">
                <Icon name="lock" className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-xl text-muted" />
                <input className={`${inputClass} pl-10`} readOnly type="password" value="password1" />
              </div>
            </Field>
            <Hotspot lit={lit} fill>
              <PrimaryButton className="mt-2 w-full py-3">Iniciar sesión</PrimaryButton>
            </Hotspot>
          </div>
          <div className="mt-8 border-t border-line pt-6 text-center">
            <p className="text-sm text-muted">¿Aún no formas parte de la red? <span className="font-semibold text-primary">Regístrate aquí</span></p>
          </div>
        </div>
      </div>
    </div>
  );
}

function Shell({
  role,
  active,
  email,
  children,
}: {
  role: "HOSTELER" | "DISTRIBUTOR";
  active: string;
  email: string;
  children: ReactNode;
}) {
  const links =
    role === "HOSTELER"
      ? ["Inicio", "Necesidades", "Proveedores"]
      : ["Inicio", "Oportunidades", "Vitrina"];

  return (
    <div className="min-h-full bg-paper">
      <header className="sticky top-0 z-10 flex h-16 items-center justify-between border-b border-line bg-surface px-5 shadow-soft md:px-8">
        <div className="flex items-center gap-8">
          <BrandMark className="h-9 w-auto max-w-[11.5rem] object-contain object-left" />
          <nav className="hidden h-16 items-center gap-6 md:flex">
            {links.map((label) => (
              <span
                key={label}
                className={`flex h-full items-center text-sm font-semibold ${
                  active === label ? "border-b-2 border-primary text-primary" : "text-muted"
                }`}
              >
                {label}
              </span>
            ))}
          </nav>
        </div>
        <div className="flex items-center gap-1">
          <span className="hidden max-w-48 truncate text-sm text-muted lg:inline">{email}</span>
          <span className="rounded-full p-2 text-muted">
            <Icon name="logout" />
          </span>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-5 py-6 md:px-8 md:py-8">{children}</main>
    </div>
  );
}

function HostelerHome({ empty, lit }: { empty?: boolean; lit?: boolean }) {
  return (
    <Shell role="HOSTELER" active="Inicio" email="ana@barria.example">
      <h1 className="font-serif text-xl font-semibold">Resumen de Actividad</h1>
      <p className="mt-1 text-sm text-muted">jueves, 27 de agosto</p>
      <div className="mb-8 mt-6 grid grid-cols-2 gap-4">
        <Card className="flex flex-col justify-between">
          <div>
            <div className="mb-2 flex items-center justify-between">
              <Icon name="list_alt" className="text-primary" />
              <span className="text-sm font-semibold text-muted">Necesidades</span>
            </div>
            <p className="font-serif text-3xl font-bold text-primary">{empty ? 0 : 1}</p>
            <p className="text-sm text-muted">Activas</p>
          </div>
          {empty ? (
            <Hotspot lit={lit} fill>
              <PrimaryButton className="mt-4 w-full">Publicar</PrimaryButton>
            </Hotspot>
          ) : (
            <PrimaryButton className="mt-4 w-full">Publicar</PrimaryButton>
          )}
        </Card>
        <div className="grid grid-rows-2 gap-4">
          <Card className="flex h-full items-center justify-between">
            <div>
              <p className="mb-1 text-sm font-semibold text-muted">Proveedores</p>
              <p className="font-serif text-xl font-semibold text-primary">0</p>
            </div>
            <span className="rounded-full bg-ok-bg p-2 text-ok">
              <Icon name="local_shipping" />
            </span>
          </Card>
          <Card className="flex h-full items-center justify-between">
            <div>
              <p className="mb-1 text-sm font-semibold text-muted">Solicitudes</p>
              <p className="font-serif text-xl font-semibold text-wait">{empty ? 0 : 1}</p>
            </div>
            <span className="rounded-full bg-wait-bg p-2 text-wait">
              <Icon name="pending_actions" />
            </span>
          </Card>
        </div>
      </div>
      {!empty && (
        <section className="mb-8">
          <h2 className="mb-4 font-serif text-xl font-semibold">En tu zona</h2>
          <p className="mb-4 text-sm text-muted">
            Ofertas destacadas de tu zona: puedes ver qué proponen. El teléfono y el email solo aparecen si conectáis en Hostely.
          </p>
          <Card className="max-w-xs">
            <div className="mb-3 h-32 rounded-lg bg-primary-container/80" />
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">Destacado</p>
            <h3 className="mt-1 font-serif text-lg font-semibold">Cerveza de temporada</h3>
            <p className="text-sm text-muted">Distribuciones Atlántico</p>
            <p className="mt-2 line-clamp-3 text-sm">Nueva referencia gallega para terraza.</p>
            <Hotspot lit={lit} fill>
              <PrimaryButton className="mt-3 w-full">Ver y solicitar</PrimaryButton>
            </Hotspot>
          </Card>
        </section>
      )}
      {empty && (
        <section>
          <h2 className="mb-4 font-serif text-xl font-semibold">Necesidades recientes</h2>
          <EmptyState title="Aún no has publicado nada">
            Di qué te falta (bebidas, congelados, limpieza…) y te mostramos quién reparte eso en tu zona.
          </EmptyState>
        </section>
      )}
    </Shell>
  );
}

function NeedsScreen({ lit }: { lit?: boolean }) {
  return (
    <Shell role="HOSTELER" active="Necesidades" email="ana@barria.example">
      <Page title="Necesidades" subtitle="Publica qué te falta. Solo las activas entran en el matching.">
        <Card>
          <h2 className="mb-4 font-serif text-xl font-semibold">Nueva necesidad</h2>
          <div className="grid gap-4">
            <Field label="Categoría">
              <select className={inputClass} defaultValue="bebidas">
                <option>Bebidas</option>
              </select>
            </Field>
            <Field label="Qué necesitas">
              <input className={inputClass} readOnly value="Bebidas para terraza" />
            </Field>
            <Hotspot lit={lit}>
              <PrimaryButton>Publicar</PrimaryButton>
            </Hotspot>
          </div>
        </Card>
        <EmptyState title="Aún no hay necesidades">
          Di qué te falta (bebidas, congelados, limpieza…) y te mostramos quién reparte eso en tu zona.
        </EmptyState>
      </Page>
    </Shell>
  );
}

function MatchScreen({ interested, lit }: { interested: boolean; lit?: boolean }) {
  return (
    <Shell role="HOSTELER" active="Proveedores" email="ana@barria.example">
      <p className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-muted">
        <Icon name="arrow_back" className="text-lg" />
        Volver a Proveedores
      </p>
      <div className="grid grid-cols-1 gap-8 md:grid-cols-12">
        <div className="space-y-6 md:col-span-8">
          <Card className="md:p-8">
            <div className="mb-6 flex items-start gap-4">
              <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-lg border border-line bg-surface-container text-primary">
                <Icon name="storefront" className="text-3xl" />
              </div>
              <div>
                <h1 className="font-serif text-2xl font-bold tracking-tight md:text-[28px] md:leading-9">
                  Distribuciones Atlántico
                </h1>
                <div className="mt-2 flex flex-wrap items-center gap-2 text-sm text-muted">
                  <RatingMini rating={{ average: 0, count: 0 }} />
                  <span>·</span>
                  <span className="inline-flex items-center gap-1">
                    <Icon name="location_on" className="text-base" />
                    Vigo, Pontevedra
                  </span>
                </div>
              </div>
            </div>
            <p className="mb-6 text-muted">Bebidas para hostelería en Galicia</p>
            <h3 className="mb-4 border-b border-line pb-2 font-serif text-xl font-semibold">Puede cubrir</h3>
            <CategoryChip>Bebidas para terraza</CategoryChip>
          </Card>
        </div>
        <div className="space-y-6 md:col-span-4">
          {!interested && (
            <Card className="text-center">
              <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-surface-container">
                <Icon name="handshake" className="text-3xl text-primary" />
              </div>
              <h3 className="mb-2 font-serif text-xl font-semibold">¿Te encaja?</h3>
              <p className="mb-6 text-sm text-muted">
                Avísale. Hasta que acepte la conexión no ves su teléfono ni él el tuyo: el contacto es solo dentro de Hostely.
              </p>
              <Hotspot lit={lit} fill>
                <PrimaryButton className="w-full py-3">Me interesa</PrimaryButton>
              </Hotspot>
            </Card>
          )}
          {interested && (
            <Card>
              <Badge tone="wait">Interés enviado</Badge>
              <p className="mt-3 text-sm text-wait">
                Ya mostraste interés. Cuando el distribuidor acepte la conexión, veréis el contacto de ambos.
              </p>
              <Hotspot lit={lit} fill>
                <PrimaryButton className="mt-4 w-full">Ver cuenta del distribuidor</PrimaryButton>
              </Hotspot>
            </Card>
          )}
        </div>
      </div>
    </Shell>
  );
}

function DistributorHome({ lit }: { lit?: boolean }) {
  return (
    <Shell role="DISTRIBUTOR" active="Inicio" email="luis@atlantico.example">
      <Page title="Resumen" subtitle="Primero las solicitudes: ahí sí tiene sentido gastar créditos.">
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
          <Card>
            <p className="text-sm font-semibold text-muted">Solicitudes de contacto</p>
            <p className="mt-1 font-serif text-3xl font-bold text-wait">1</p>
            <p className="mt-2 text-sm text-muted">Hosteleros que ya mostraron interés.</p>
            <div className="mt-3">
              <Hotspot lit={lit}>
                <span className="text-sm font-semibold text-primary">Revisar solicitudes</span>
              </Hotspot>
            </div>
          </Card>
          <Card>
            <p className="text-sm font-semibold text-muted">Tus clientes</p>
            <p className="mt-1 font-serif text-3xl font-bold text-primary">0</p>
            <p className="mt-2 text-sm text-muted">Conexiones aceptadas.</p>
          </Card>
          <Card>
            <p className="text-sm font-semibold text-muted">Compatibles sin interés</p>
            <p className="mt-1 font-serif text-3xl font-bold">2</p>
            <p className="mt-2 text-sm text-muted">No gastes créditos aquí.</p>
          </Card>
          <Card>
            <p className="text-sm font-semibold text-muted">Créditos disponibles</p>
            <p className="mt-1 font-serif text-3xl font-bold text-primary">10</p>
            <p className="mt-2 text-sm text-muted">Tienes vitrina activa: aceptar solicitudes no gasta créditos extra.</p>
          </Card>
        </div>
      </Page>
    </Shell>
  );
}

function OppsScreen({ lit }: { lit?: boolean }) {
  return (
    <Shell role="DISTRIBUTOR" active="Oportunidades" email="luis@atlantico.example">
      <Page
        title="Gestión de oportunidades"
        subtitle="Administra tus conexiones y descubre clientes de tu zona."
        action={
          <div className="flex min-w-48 items-center gap-4 rounded-md border border-line bg-surface p-4 shadow-soft">
            <div className="flex h-10 w-10 items-center justify-center rounded-full bg-surface-container text-primary">
              <Icon name="toll" />
            </div>
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-muted">Saldo disponible</p>
              <p className="font-serif text-xl font-semibold">10 <span className="text-sm font-normal text-muted">créditos</span></p>
            </div>
          </div>
        }
      >
        <SectionTitle icon={<Icon name="waving_hand" className="text-wait" />} badge={<Badge tone="wait">1 nuevas</Badge>}>
          Solicitudes de contacto
        </SectionTitle>
        <Card className="overflow-hidden p-0 md:p-0">
          <div className="flex flex-col items-start justify-between gap-4 p-6 md:flex-row md:items-center">
            <div className="flex items-start gap-4">
              <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-md border border-line bg-surface-container text-muted">
                <Icon name="restaurant" />
              </div>
              <div>
                <div className="mb-1 flex flex-wrap items-center gap-2">
                  <h3 className="text-sm font-semibold">Restaurante · Pontevedra</h3>
                  <Badge tone="wait">
                    <Icon name="lock" className="mr-1 text-sm" />
                    Privado
                  </Badge>
                </div>
                <p className="text-sm text-muted">Bebidas · Pontevedra</p>
                <div className="mt-1">
                  <RatingView rating={{ average: 0, count: 0 }} />
                </div>
              </div>
            </div>
            <Hotspot lit={lit}>
              <PrimaryButton>
                Aceptar conexión
                <span className="rounded bg-black/20 px-2 py-0.5 text-xs text-white">vitrina</span>
              </PrimaryButton>
            </Hotspot>
          </div>
        </Card>
      </Page>
    </Shell>
  );
}

function OppDetailScreen({ unlocked, lit }: { unlocked: boolean; lit?: boolean }) {
  return (
    <Shell role="DISTRIBUTOR" active="Oportunidades" email="luis@atlantico.example">
      <p className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-muted">
        <Icon name="arrow_back" className="text-lg" />
        Volver a Oportunidades
      </p>
      <div className="grid grid-cols-1 gap-8 md:grid-cols-12">
        <div className="md:col-span-8">
          <Card className="md:p-8">
            <span className="inline-flex items-center gap-1 rounded-full bg-surface-container px-2 py-1 text-xs font-medium text-muted">
              <Icon name="restaurant" className="text-sm" />
              Restaurante
            </span>
            <h1 className="mt-4 font-serif text-2xl font-bold tracking-tight md:text-[28px] md:leading-9">
              {unlocked ? "Restaurante Barria" : "Restaurante · Pontevedra"}
            </h1>
            <p className="mt-2 flex items-center gap-2 text-muted">
              <Icon name="location_on" className="text-lg" />
              Pontevedra, Pontevedra
            </p>
            <div className="mt-3">
              <RatingView rating={{ average: 0, count: 0 }} />
            </div>
            <p className="mt-4">Cocina gallega de mercado</p>
            <h3 className="mb-4 mt-6 border-b border-line pb-2 font-serif text-xl font-semibold">Necesidades actuales</h3>
            <div className="flex items-start gap-3 rounded-lg border border-line bg-surface-bright p-4">
              <Icon name="inventory_2" className="mt-1 text-primary" />
              <div>
                <h4 className="text-sm font-semibold">Bebidas para terraza</h4>
                <p className="mt-1 text-sm text-muted">Bebidas</p>
              </div>
            </div>
          </Card>
        </div>
        <div className="md:col-span-4">
          {!unlocked && (
            <Card className="text-center">
              <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-wait-bg">
                <Icon name="lock" className="text-3xl text-wait" />
              </div>
              <h3 className="mb-2 font-serif text-xl font-semibold">Contacto oculto</h3>
              <p className="mb-6 text-sm text-muted">
                El hostelero pidió contacto. Tienes vitrina activa: aceptar no gasta créditos extra y veréis el teléfono y el email de ambos.
              </p>
              <Hotspot lit={lit} fill>
                <PrimaryButton className="mb-4 w-full py-3">
                  <Icon name="key" className="text-lg" />
                  Aceptar conexión · incluida en vitrina
                </PrimaryButton>
              </Hotspot>
              <div className="flex items-center justify-between rounded-lg border border-line bg-surface-bright px-4 py-3">
                <span className="text-sm text-muted">Saldo actual</span>
                <span className="inline-flex items-center gap-1 text-sm font-semibold">
                  <Icon name="toll" className="text-base" />
                  10 créditos
                </span>
              </div>
            </Card>
          )}
          {unlocked && (
            <Card>
              <div className="mb-6 flex items-center justify-between border-b border-line pb-4">
                <h3 className="font-serif text-xl font-semibold">Contacto desbloqueado</h3>
                <Badge tone="ok">
                  <Icon name="check_circle" className="mr-1 text-sm" />
                  Conectado
                </Badge>
              </div>
              <div className="space-y-3 text-sm">
                <p><span className="text-xs text-muted">Nombre comercial</span><br />Restaurante Barria</p>
                <p><span className="text-xs text-muted">Responsable</span><br />Ana</p>
                <p><span className="text-xs text-muted">Teléfono</span><br />666 111 222</p>
                <p><span className="text-xs text-muted">Email</span><br />contacto@barria.example</p>
              </div>
              <Hotspot lit={lit} fill>
                <PrimaryButton className="mt-6 w-full">Ver vitrina destacada</PrimaryButton>
              </Hotspot>
            </Card>
          )}
        </div>
      </div>
    </Shell>
  );
}

function AdsScreen() {
  return (
    <Shell role="DISTRIBUTOR" active="Vitrina" email="luis@atlantico.example">
      <Page
        title="Vitrina destacada"
        subtitle="Los hosteleros de tu zona ven la oferta (foto, titular y texto), no tu teléfono ni email. Si te piden contacto durante estos 7 días, aceptar la conexión no gasta el crédito de 1 cliente: ya está incluido en la vitrina."
      >
        <Card>
          <p className="text-sm text-muted">
            Saldo: <strong className="text-ink">10</strong> · Publicar cuesta <strong className="text-ink">10 créditos</strong> y dura 7 días.
            Ahora mismo las nuevas conexiones salen a 0 créditos.
          </p>
        </Card>
        <Card>
          <p className="text-xs font-semibold uppercase tracking-wider text-primary">Activa</p>
          <h3 className="mt-2 font-serif text-xl font-semibold">Cerveza de temporada</h3>
          <p className="text-sm text-muted">Nueva referencia gallega para terraza.</p>
        </Card>
      </Page>
    </Shell>
  );
}

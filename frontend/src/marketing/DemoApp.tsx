import { useLayoutEffect, useRef, useState, type ReactNode } from "react";
import { BrandMark } from "../components/BrandMark";
import { Icon } from "../components/Icon";
import { Badge, CategoryChip } from "../components/ui";

type Role = "HOSTELER" | "DISTRIBUTOR";
type SceneId =
  | "home"
  | "need"
  | "providers"
  | "ask"
  | "wait"
  | "zones"
  | "opps"
  | "detail"
  | "open";

type Point = { x: number; y: number };

type Scene = {
  id: SceneId;
  role: Role;
  who: string;
  nav: string;
  title: string;
  body: string;
  click: string | null;
  fallback: Point;
};

const SCENES: Scene[] = [
  {
    id: "home",
    role: "HOSTELER",
    who: "Ana · Restaurante Barria",
    nav: "Inicio",
    title: "Ana entra a su panel",
    body: "No busca un listado. Quiere publicar lo que le falta al local, en Pontevedra.",
    click: "Publicar",
    fallback: { x: 24, y: 52 },
  },
  {
    id: "need",
    role: "HOSTELER",
    who: "Ana · Restaurante Barria",
    nav: "Necesidades",
    title: "Publica una necesidad real",
    body: "«Bebidas para terraza». Solo las activas entran en el matching de zona y categoría.",
    click: "Publicar",
    fallback: { x: 22, y: 72 },
  },
  {
    id: "providers",
    role: "HOSTELER",
    who: "Ana · Restaurante Barria",
    nav: "Proveedores",
    title: "Ve quién cubre su zona",
    body: "Atlántico aparece porque reparte bebidas donde está el bar. Todavía no hay teléfonos.",
    click: "Ver Atlántico",
    fallback: { x: 50, y: 42 },
  },
  {
    id: "ask",
    role: "HOSTELER",
    who: "Ana · Restaurante Barria",
    nav: "Proveedores",
    title: "Pide que le llamen",
    body: "El interés lo marca ella. Hostely sigue ocultando el móvil de los dos.",
    click: "Me interesa",
    fallback: { x: 50, y: 74 },
  },
  {
    id: "wait",
    role: "HOSTELER",
    who: "Ana · Restaurante Barria",
    nav: "Proveedores",
    title: "El teléfono sigue oculto",
    body: "Ana ya pidió contacto. Hasta que Luis acepte, nadie ve el número de nadie.",
    click: null,
    fallback: { x: 50, y: 58 },
  },
  {
    id: "zones",
    role: "DISTRIBUTOR",
    who: "Luis · Distribuciones Atlántico",
    nav: "Zonas",
    title: "Luis define dónde reparte",
    body: "Una zona en Pontevedra, categoría bebidas. Por eso el bar de Ana le ha coincidido.",
    click: "Guardar zona",
    fallback: { x: 24, y: 78 },
  },
  {
    id: "opps",
    role: "DISTRIBUTOR",
    who: "Luis · Distribuciones Atlántico",
    nav: "Oportunidades",
    title: "Le llega una solicitud",
    body: "Ve tipo de local, ciudad y categoría. No el nombre del bar ni el móvil.",
    click: "Abrir solicitud",
    fallback: { x: 50, y: 48 },
  },
  {
    id: "detail",
    role: "DISTRIBUTOR",
    who: "Luis · Distribuciones Atlántico",
    nav: "Oportunidades",
    title: "Acepta solo porque ella pidió",
    body: "1 crédito = 1 cliente cualificado. Con vitrina activa, esta conexión sale a 0.",
    click: "Aceptar conexión",
    fallback: { x: 50, y: 74 },
  },
  {
    id: "open",
    role: "DISTRIBUTOR",
    who: "Luis · Distribuciones Atlántico",
    nav: "Oportunidades",
    title: "Ahora sí: teléfono y email",
    body: "Restaurante Barria, Ana, 666 111 222. El contrato de suministro lo cierran ellos.",
    click: null,
    fallback: { x: 38, y: 48 },
  },
];

const REST: Point = { x: 86, y: 82 };
const TIP_X = 5;
const TIP_Y = 3;
const TITLE = "Bebidas para terraza";
const HOLD_W = 1.65;
const TRAVEL_W = 0.34;

function clamp(value: number, min: number, max: number) {
  return Math.min(max, Math.max(min, value));
}

function clamp01(value: number) {
  return clamp(value, 0, 1);
}

function lerp(a: number, b: number, t: number) {
  return a + (b - a) * t;
}

function lerpPoint(a: Point, b: Point, t: number): Point {
  return { x: lerp(a.x, b.x, t), y: lerp(a.y, b.y, t) };
}

function smoothstep(u: number) {
  const x = clamp01(u);
  return x * x * (3 - 2 * x);
}

function pulse(p: number, center: number, width: number) {
  const d = Math.abs(p - center) / width;
  if (d >= 1) return 0;
  return 1 - d * d;
}

type Tape = {
  camera: number;
  hold: number;
  travel: number;
  from: number;
  to: number;
};

function sampleTape(progress: number): Tape {
  const n = SCENES.length;
  const total = n * HOLD_W + (n - 1) * TRAVEL_W;
  let pos = clamp01(progress) * total;
  for (let i = 0; i < n; i += 1) {
    if (pos <= HOLD_W + 1e-9) {
      return { camera: i, hold: clamp01(pos / HOLD_W), travel: 0, from: i, to: i };
    }
    pos -= HOLD_W;
    if (i >= n - 1) break;
    if (pos <= TRAVEL_W + 1e-9) {
      const travel = smoothstep(pos / TRAVEL_W);
      return { camera: i + travel, hold: 1, travel, from: i, to: i + 1 };
    }
    pos -= TRAVEL_W;
  }
  return { camera: n - 1, hold: 1, travel: 0, from: n - 1, to: n - 1 };
}

function playOf(index: number, tape: Tape) {
  if (tape.travel > 0) {
    if (index === tape.from) return 1;
    if (index === tape.to) return 0;
    return index < tape.from ? 1 : 0;
  }
  if (index === tape.from) return tape.hold;
  return index < tape.from ? 1 : 0;
}

function hitOf(hits: Partial<Record<SceneId, Point>>, scene: Scene) {
  return hits[scene.id] ?? scene.fallback;
}

function inFilm(index: number, local: Point, camera: number): Point {
  return { x: local.x, y: local.y + (index - camera) * 100 };
}

function cursorAt(tape: Tape, hits: Partial<Record<SceneId, Point>>) {
  if (tape.travel > 0) {
    const from = SCENES[tape.from];
    const to = SCENES[tape.to];
    const point = lerpPoint(
      inFilm(tape.from, hitOf(hits, from), tape.camera),
      inFilm(tape.to, hitOf(hits, to), tape.camera),
      tape.travel,
    );
    return { point, click: 0, label: "", labelOpacity: 0 };
  }
  const scene = SCENES[tape.from];
  const target = hitOf(hits, scene);
  const move = smoothstep(Math.min(1, tape.hold / 0.4));
  const point = lerpPoint(REST, target, move);
  const click = scene.click ? pulse(tape.hold, 0.64, 0.11) : 0;
  const labelOpacity = scene.click ? clamp01((tape.hold - 0.3) / 0.16) : 0;
  return { point, click, label: scene.click ?? "", labelOpacity };
}

export function DemoApp({ progress }: { progress: number }) {
  const tape = sampleTape(progress);
  const filmRef = useRef<HTMLDivElement>(null);
  const hitsRef = useRef<Partial<Record<SceneId, Point>>>({});
  const [hits, setHits] = useState<Partial<Record<SceneId, Point>>>({});
  const cursor = cursorAt(tape, hits);
  const shown = SCENES[tape.travel > 0.5 ? tape.to : tape.from];

  useLayoutEffect(() => {
    const film = filmRef.current;
    if (!film) return;
    const capture = () => {
      const next = { ...hitsRef.current };
      let changed = false;
      film.querySelectorAll<HTMLElement>("[data-demo-layer]").forEach((layer) => {
        const id = layer.dataset.demoLayer as SceneId | undefined;
        const el = layer.querySelector<HTMLElement>("[data-demo-hit]");
        if (!id || !el) return;
        const layerBox = layer.getBoundingClientRect();
        const hitBox = el.getBoundingClientRect();
        if (layerBox.width < 8 || layerBox.height < 8 || hitBox.width < 2) return;
        const point = {
          x: ((hitBox.left + hitBox.width / 2 - layerBox.left) / layerBox.width) * 100,
          y: ((hitBox.top + hitBox.height / 2 - layerBox.top) / layerBox.height) * 100,
        };
        const prev = next[id];
        if (!prev || Math.abs(prev.x - point.x) > 0.12 || Math.abs(prev.y - point.y) > 0.12) {
          next[id] = point;
          changed = true;
        }
      });
      if (!changed) return;
      hitsRef.current = next;
      setHits(next);
    };
    capture();
    const frame = requestAnimationFrame(capture);
    const observer = new ResizeObserver(capture);
    observer.observe(film);
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
    };
  }, [progress]);

  return (
    <div className="pointer-events-none flex h-full min-h-0 flex-col">
      <div className="relative mb-3 h-[6.75rem] shrink-0 overflow-hidden sm:h-[7.25rem]">
        {SCENES.map((scene, index) => (
          <Caption key={scene.id} scene={scene} index={index} shift={index - tape.camera} />
        ))}
      </div>

      <div className="flex min-h-0 min-w-0 flex-1 flex-col overflow-hidden rounded-2xl border border-line bg-surface shadow-soft">
        <div className="flex h-9 shrink-0 items-center justify-between gap-3 border-b border-line px-4">
          <div className="flex items-center gap-2">
            <span className="flex gap-1.5">
              <span className="h-2 w-2 rounded-full bg-line" />
              <span className="h-2 w-2 rounded-full bg-line" />
              <span className="h-2 w-2 rounded-full bg-line" />
            </span>
            <span className="hidden text-xs text-muted sm:inline">app.hostely.local</span>
          </div>
          <p className="text-xs font-semibold text-primary">
            {shown.role === "HOSTELER" ? "Pantalla de Ana" : "Pantalla de Luis"}
          </p>
        </div>
        <div ref={filmRef} className="demo-film relative min-h-0 flex-1 overflow-hidden bg-paper">
          {SCENES.map((scene, index) => (
            <div
              key={scene.id}
              data-demo-layer={scene.id}
              className="demo-layer absolute inset-0 bg-paper"
              style={{ transform: `translate3d(0, ${(index - tape.camera) * 100}%, 0)` }}
            >
              <Screen id={scene.id} play={playOf(index, tape)} glow={index === tape.from ? cursor.click : 0} />
            </div>
          ))}
          <Mouse
            x={cursor.point.x}
            y={cursor.point.y}
            click={cursor.click}
            label={cursor.label}
            labelOpacity={cursor.labelOpacity}
          />
        </div>
        <div className="h-[2px] shrink-0 bg-surface-container">
          <div className="h-full bg-primary" style={{ width: `${clamp01(progress) * 100}%` }} />
        </div>
      </div>
    </div>
  );
}

function Caption({ scene, index, shift }: { scene: Scene; index: number; shift: number }) {
  return (
    <div
      className="absolute inset-0 flex flex-col justify-end pb-1"
      style={{ transform: `translate3d(0, ${shift * 100}%, 0)` }}
    >
      <div className="flex flex-wrap items-center gap-2">
        <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
          scene.role === "HOSTELER" ? "bg-primary text-white" : "bg-wait-bg text-wait"
        }`}>
          {scene.role === "HOSTELER" ? "Hostelero" : "Distribuidor"}
        </span>
        <span className="text-sm text-muted">{scene.who}</span>
        <span className="text-xs font-semibold uppercase tracking-[0.16em] text-primary">
          Paso {index + 1} / {SCENES.length}
        </span>
      </div>
      <h3 className="mt-1 font-serif text-xl font-semibold tracking-tight md:text-2xl">{scene.title}</h3>
      <p className="mt-0.5 max-w-3xl text-sm leading-6 text-muted">{scene.body}</p>
    </div>
  );
}

function Mouse({
  x,
  y,
  click,
  label,
  labelOpacity,
}: {
  x: number;
  y: number;
  click: number;
  label: string;
  labelOpacity: number;
}) {
  const hidden = y < -8 || y > 108 || x < -8 || x > 108;
  const scale = 1 - click * 0.14;
  return (
    <div
      className="pointer-events-none absolute z-30"
      style={{
        left: `${x}%`,
        top: `${y}%`,
        transform: `translate(-${TIP_X}px, -${TIP_Y}px) scale(${scale})`,
        transformOrigin: `${TIP_X}px ${TIP_Y}px`,
        opacity: hidden ? 0 : 1,
        willChange: "left, top, transform",
      }}
    >
      <span
        className="absolute rounded-full bg-primary/35"
        style={{
          left: TIP_X,
          top: TIP_Y,
          width: 40,
          height: 40,
          opacity: click,
          transform: `translate(-50%, -50%) scale(${0.4 + click})`,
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
      {label ? (
        <span
          className="absolute -top-8 left-3 whitespace-nowrap rounded-md bg-ink px-2 py-1 text-[11px] font-semibold text-white"
          style={{ opacity: labelOpacity }}
        >
          {label}
        </span>
      ) : null}
    </div>
  );
}

function Screen({ id, play, glow }: { id: SceneId; play: number; glow: number }) {
  if (id === "home") return <HomeScreen glow={glow} />;
  if (id === "need") return <NeedScreen play={play} glow={glow} />;
  if (id === "providers") return <ProvidersScreen glow={glow} />;
  if (id === "ask") return <AskScreen play={play} glow={glow} />;
  if (id === "wait") return <WaitScreen />;
  if (id === "zones") return <ZonesScreen glow={glow} />;
  if (id === "opps") return <OppsScreen glow={glow} />;
  if (id === "detail") return <DetailScreen play={play} glow={glow} />;
  return <OpenScreen />;
}

function DemoShell({
  role,
  active,
  children,
}: {
  role: Role;
  active: string;
  children: ReactNode;
}) {
  const links = role === "HOSTELER"
    ? ["Inicio", "Necesidades", "Proveedores"]
    : ["Inicio", "Oportunidades", "Zonas", "Créditos"];
  return (
    <div className="flex h-full min-h-0 flex-col bg-paper">
      <header className="flex h-10 shrink-0 items-center justify-between border-b border-line bg-surface px-4">
        <div className="flex min-w-0 items-center gap-4">
          <BrandMark className="h-6 w-auto max-w-[8rem] object-contain object-left" />
          <nav className="hidden items-center gap-3 text-[11px] font-semibold sm:flex">
            {links.map((label) => (
              <span key={label} className={active === label ? "text-primary" : "text-muted"}>{label}</span>
            ))}
          </nav>
        </div>
        <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wider ${
          role === "HOSTELER" ? "bg-primary-fixed text-primary" : "bg-wait-bg text-wait"
        }`}>
          {role === "HOSTELER" ? "Hostelero" : "Distribuidor"}
        </span>
      </header>
      <div className="min-h-0 flex-1 overflow-hidden px-4 py-3 sm:px-5">{children}</div>
    </div>
  );
}

function Hit({
  id,
  children,
  glow,
  fill,
}: {
  id: SceneId;
  children: ReactNode;
  glow?: number;
  fill?: boolean;
}) {
  const amount = glow ?? 0;
  return (
    <span
      data-demo-hit={id}
      className={`relative inline-flex max-w-full rounded-xl ${fill ? "w-full" : "w-fit"}`}
      style={{
        boxShadow: amount > 0.02 ? `0 0 0 ${5 + amount * 12}px rgb(40 68 52 / ${0.42 * amount})` : undefined,
        outline: amount > 0.12 ? `2px solid rgb(40 68 52 / ${0.45 * amount})` : undefined,
        outlineOffset: 3,
      }}
    >
      {children}
    </span>
  );
}

function FakeButton({ children, className = "" }: { children: ReactNode; className?: string }) {
  return (
    <span className={`inline-flex w-full items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-white ${className}`}>
      {children}
    </span>
  );
}

function HomeScreen({ glow }: { glow: number }) {
  return (
    <DemoShell role="HOSTELER" active="Inicio">
      <p className="font-serif text-lg font-semibold">Resumen de actividad</p>
      <p className="text-xs text-muted">Restaurante Barria · Pontevedra</p>
      <div className="mt-3 grid grid-cols-2 gap-3">
        <div className="rounded-xl border border-line bg-surface p-3">
          <p className="text-xs font-semibold text-muted">Necesidades</p>
          <p className="font-serif text-3xl font-bold text-primary">0</p>
          <p className="mb-3 text-xs text-muted">Activas</p>
          <Hit id="home" glow={glow}>
            <FakeButton className="px-4 py-2">Publicar</FakeButton>
          </Hit>
        </div>
        <div className="space-y-3">
          <div className="rounded-xl border border-line bg-surface px-3 py-2.5">
            <p className="text-xs font-semibold text-muted">Proveedores</p>
            <p className="font-serif text-xl font-semibold text-primary">0</p>
          </div>
          <div className="rounded-xl border border-line bg-surface px-3 py-2.5">
            <p className="text-xs font-semibold text-muted">Solicitudes</p>
            <p className="font-serif text-xl font-semibold text-wait">0</p>
          </div>
        </div>
      </div>
    </DemoShell>
  );
}

function NeedScreen({ play, glow }: { play: number; glow: number }) {
  const typed = TITLE.slice(0, Math.round(TITLE.length * smoothstep(Math.min(1, play / 0.45))));
  const published = play > 0.68;
  return (
    <DemoShell role="HOSTELER" active="Necesidades">
      <p className="font-serif text-lg font-semibold">Nueva necesidad</p>
      <div className="mt-3 rounded-xl border border-line bg-surface p-3">
        <p className="text-xs font-semibold text-muted">Plantilla</p>
        <p className="mt-1 w-fit rounded-full bg-primary-fixed px-2.5 py-1 text-[11px] font-medium text-primary">
          Busco proveedor de bebidas
        </p>
        <p className="mt-3 text-xs font-semibold text-muted">Qué necesita</p>
        <p className="mt-1 min-h-[2.25rem] rounded-lg bg-surface-container px-3 py-2 text-sm">
          {typed}
          <span className="ml-px inline-block h-4 w-px translate-y-0.5 bg-primary" style={{ opacity: typed.length < TITLE.length ? 1 : 0 }} />
        </p>
        <div className="mt-3">
          <Hit id="need" glow={glow}>
            <FakeButton className="w-auto px-5">
              {published ? <><Icon name="check_circle" filled className="text-lg" /> Publicada</> : "Publicar"}
            </FakeButton>
          </Hit>
        </div>
      </div>
    </DemoShell>
  );
}

function ProvidersScreen({ glow }: { glow: number }) {
  return (
    <DemoShell role="HOSTELER" active="Proveedores">
      <p className="font-serif text-lg font-semibold">Proveedores</p>
      <p className="text-xs text-muted">Quién cubre tus necesidades en zona.</p>
      <div className="mt-3">
        <Hit id="providers" glow={glow} fill>
          <div className="w-full rounded-xl border border-primary/35 bg-surface p-3">
            <div className="flex items-center gap-3">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-surface-container text-primary">
                <Icon name="storefront" />
              </span>
              <div className="min-w-0 flex-1">
                <p className="font-serif font-semibold">Distribuciones Atlántico</p>
                <p className="text-xs text-muted">Vigo · Bebidas</p>
              </div>
              <Icon name="chevron_right" className="text-muted" />
            </div>
          </div>
        </Hit>
      </div>
      <div className="mt-2 rounded-xl border border-line bg-surface p-3 opacity-50">
        <p className="text-sm font-semibold">Rías Baixas Food</p>
        <p className="text-xs text-muted">Alimentación · no cubre esta necesidad</p>
      </div>
    </DemoShell>
  );
}

function AskScreen({ play, glow }: { play: number; glow: number }) {
  const sent = play > 0.68;
  return (
    <DemoShell role="HOSTELER" active="Proveedores">
      <p className="font-serif text-lg font-semibold">Distribuciones Atlántico</p>
      <p className="text-sm text-muted">Vigo · Pontevedra</p>
      <div className="mt-2"><CategoryChip>Bebidas para terraza</CategoryChip></div>
      <p className="mt-3 rounded-lg border border-line bg-surface px-3 py-2 text-sm text-muted">
        <Icon name="lock" className="mr-1 align-middle text-base" />
        Teléfono y email ocultos hasta que acepte.
      </p>
      <div className="mt-3">
        <Hit id="ask" glow={glow} fill>
          <FakeButton className="py-2.5">
            {sent ? <><Icon name="check_circle" filled /> Interés enviado</> : "Me interesa"}
          </FakeButton>
        </Hit>
      </div>
    </DemoShell>
  );
}

function WaitScreen() {
  return (
    <DemoShell role="HOSTELER" active="Proveedores">
      <p className="flex items-center gap-2 font-serif text-lg font-semibold">
        <Icon name="schedule" className="text-wait" />
        Esperando respuesta
      </p>
      <div className="mt-3 rounded-xl border border-line bg-surface p-3">
        <Badge tone="wait">Interés enviado</Badge>
        <p className="mt-2 font-serif font-semibold">Distribuciones Atlántico</p>
        <p className="mt-1 text-sm text-wait">El móvil no se enseña todavía.</p>
        <div data-demo-hit="wait" className="mt-3 space-y-1.5 rounded-lg border border-dashed border-line bg-surface-bright p-3 text-sm text-muted">
          <p>Teléfono · ••••••••</p>
          <p>Email · ••••@••••</p>
        </div>
      </div>
    </DemoShell>
  );
}

function ZonesScreen({ glow }: { glow: number }) {
  return (
    <DemoShell role="DISTRIBUTOR" active="Zonas">
      <p className="font-serif text-lg font-semibold">Zonas de cobertura</p>
      <div className="relative mt-3 h-28 overflow-hidden rounded-xl border border-line bg-surface-container">
        <div className="absolute left-[20%] top-[18%] h-[62%] w-[50%] rounded-[46%] border-2 border-primary bg-primary/20" />
        <span className="absolute bottom-2 left-2 rounded-md bg-surface px-2 py-0.5 text-[11px] font-semibold">Pontevedra</span>
      </div>
      <div className="mt-2 flex items-center justify-between text-sm">
        <span>Zona Pontevedra · Bebidas</span>
        <Badge tone="ok">Activa</Badge>
      </div>
      <div className="mt-3">
        <Hit id="zones" glow={glow}>
          <FakeButton className="w-auto px-4 py-2">Guardar zona</FakeButton>
        </Hit>
      </div>
    </DemoShell>
  );
}

function OppsScreen({ glow }: { glow: number }) {
  return (
    <DemoShell role="DISTRIBUTOR" active="Oportunidades">
      <div className="flex items-end justify-between gap-3">
        <p className="font-serif text-lg font-semibold">Gestión de oportunidades</p>
        <p className="text-sm text-muted">Saldo <span className="font-serif text-lg font-semibold text-primary">10</span></p>
      </div>
      <p className="mt-3 text-xs font-semibold text-muted">Solicitudes de contacto</p>
      <div className="mt-1.5">
        <Hit id="opps" glow={glow} fill>
          <div className="w-full rounded-xl border border-primary/35 bg-surface p-3">
            <div className="flex items-center justify-between gap-2">
              <p className="text-sm font-semibold">Restaurante · Pontevedra</p>
              <Badge tone="wait"><Icon name="lock" className="mr-1 text-sm" />Privado</Badge>
            </div>
            <p className="mt-1 text-xs text-muted">Bebidas para terraza · ya mostró interés</p>
          </div>
        </Hit>
      </div>
    </DemoShell>
  );
}

function DetailScreen({ play, glow }: { play: number; glow: number }) {
  const accepted = play > 0.68;
  return (
    <DemoShell role="DISTRIBUTOR" active="Oportunidades">
      <div className="flex flex-wrap items-center gap-2">
        <p className="font-serif text-lg font-semibold">{accepted ? "Restaurante Barria" : "Restaurante · Pontevedra"}</p>
        <Badge tone={accepted ? "ok" : "wait"}>{accepted ? "Conectado" : "Privado"}</Badge>
      </div>
      <p className="mt-1 text-sm text-muted">Bebidas para terraza</p>
      <p className="mt-2 text-sm text-muted">El hostelero ya pidió contacto. Con vitrina, esta sale a 0 créditos.</p>
      <div className="mt-3">
        <Hit id="detail" glow={glow} fill>
          <FakeButton className="py-2.5">
            {accepted ? (
              <><Icon name="check_circle" filled /> Conexión aceptada</>
            ) : (
              <>Aceptar conexión <span className="rounded bg-black/20 px-2 py-0.5 text-[11px]">0 créditos</span></>
            )}
          </FakeButton>
        </Hit>
      </div>
    </DemoShell>
  );
}

function OpenScreen() {
  return (
    <DemoShell role="DISTRIBUTOR" active="Oportunidades">
      <div className="rounded-xl border border-line bg-surface p-4">
        <div className="mb-3 flex items-center justify-between">
          <p className="font-serif text-lg font-semibold">Restaurante Barria</p>
          <Badge tone="ok">Conectado</Badge>
        </div>
        <div className="space-y-2 text-sm">
          <p className="flex items-center gap-2">
            <Icon name="person" className="text-muted" />
            Ana
          </p>
          <p data-demo-hit="open" className="flex w-fit items-center gap-2 font-semibold text-primary">
            <Icon name="call" className="text-muted" />
            666 111 222
          </p>
          <p className="flex items-center gap-2 font-semibold text-primary">
            <Icon name="mail" className="text-muted" />
            contacto@barria.example
          </p>
        </div>
      </div>
    </DemoShell>
  );
}

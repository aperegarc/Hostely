import { useLayoutEffect, useRef, useState, type ReactNode } from "react";
import { BrandMark } from "../components/BrandMark";
import { Icon } from "../components/Icon";
import { Badge } from "../components/ui";

type Role = "HOSTELER" | "DISTRIBUTOR";
type SceneId =
  | "home"
  | "need"
  | "providers"
  | "ask"
  | "wait"
  | "called"
  | "zones"
  | "opps"
  | "detail"
  | "open";

type Point = { x: number; y: number };

type Scene = {
  id: SceneId;
  role: Role;
  nav: string;
  title: string;
  body: string;
  tap: string | null;
  fallback: Point;
};

const SCENES: Scene[] = [
  {
    id: "home",
    role: "HOSTELER",
    nav: "Inicio",
    title: "Ana abre Hostely en el móvil",
    body: "Entre servicio y servicio. No busca un listado: quiere publicar lo que le falta al local.",
    tap: "Publicar",
    fallback: { x: 28, y: 50 },
  },
  {
    id: "need",
    role: "HOSTELER",
    nav: "Necesidades",
    title: "Publica una necesidad real",
    body: "«Bebidas para terraza». Solo las activas entran en el matching de zona y categoría.",
    tap: "Publicar",
    fallback: { x: 30, y: 60 },
  },
  {
    id: "providers",
    role: "HOSTELER",
    nav: "Proveedores",
    title: "Compara sin ver marcas",
    body: "Tres distribuidores reparten bebidas en su zona. Ve días de reparto, pedido mínimo y valoración, pero no quién es cada uno.",
    tap: "Este",
    fallback: { x: 50, y: 34 },
  },
  {
    id: "ask",
    role: "HOSTELER",
    nav: "Proveedores",
    title: "Pide que le llamen",
    body: "Puede pedirlo a 3 como máximo por necesidad: así cada distribuidor sabe que compite con pocos.",
    tap: "Me interesa",
    fallback: { x: 50, y: 62 },
  },
  {
    id: "wait",
    role: "HOSTELER",
    nav: "Proveedores",
    title: "El teléfono sigue oculto",
    body: "Hasta que el distribuidor acepte, nadie ve el número de nadie. Ana sigue con su servicio.",
    tap: null,
    fallback: { x: 50, y: 52 },
  },
  {
    id: "called",
    role: "HOSTELER",
    nav: "Proveedores",
    title: "Y le llaman a ella",
    body: "Al aceptar se descubre quién es: Distribuciones Atlántico, con su teléfono y su catálogo. Ana no ha pagado nada.",
    tap: "Llamar",
    fallback: { x: 50, y: 60 },
  },
  {
    id: "zones",
    role: "DISTRIBUTOR",
    nav: "Zonas",
    title: "Luis define dónde reparte",
    body: "Una zona en Pontevedra, categoría bebidas. Por eso el bar de Ana le ha coincidido.",
    tap: "Guardar zona",
    fallback: { x: 30, y: 62 },
  },
  {
    id: "opps",
    role: "DISTRIBUTOR",
    nav: "Oportunidades",
    title: "Le llega una solicitud",
    body: "Ve tipo de local, ciudad y categoría. No el nombre del bar ni el móvil.",
    tap: "Abrir",
    fallback: { x: 50, y: 46 },
  },
  {
    id: "detail",
    role: "DISTRIBUTOR",
    nav: "Oportunidades",
    title: "Acepta porque ella pidió",
    body: "Sabe cuánto pide y con cuántos compite antes de pagar. 1 crédito = 1 cliente que ya pidió contacto.",
    tap: "Aceptar",
    fallback: { x: 50, y: 60 },
  },
  {
    id: "open",
    role: "DISTRIBUTOR",
    nav: "Oportunidades",
    title: "Ahora sí: teléfono y email",
    body: "Un toque y la está llamando. El contrato de suministro lo cierran ellos.",
    tap: "Llamar",
    fallback: { x: 50, y: 56 },
  },
];

const PEOPLE: Record<Role, { name: string; business: string; label: string }> = {
  HOSTELER: { name: "Ana", business: "Restaurante Barria", label: "Hostelero" },
  DISTRIBUTOR: { name: "Luis", business: "Distribuciones Atlántico", label: "Distribuidor" },
};

const NAV: Record<Role, { label: string; icon: string }[]> = {
  HOSTELER: [
    { label: "Inicio", icon: "home" },
    { label: "Necesidades", icon: "list_alt" },
    { label: "Proveedores", icon: "local_shipping" },
    { label: "Negocio", icon: "storefront" },
  ],
  DISTRIBUTOR: [
    { label: "Inicio", icon: "home" },
    { label: "Oportunidades", icon: "handshake" },
    { label: "Correos", icon: "mail" },
    { label: "Zonas", icon: "map" },
    { label: "Más", icon: "menu" },
  ],
};

const REST: Point = { x: 78, y: 88 };
const TITLE = "Bebidas para terraza";
const HOLD_W = 1.65;
const TRAVEL_W = 0.34;

export type DemoRole = Role;

export function scenesFor(role: Role) {
  return SCENES.filter((scene) => scene.role === role);
}

function totalWeight(n: number) {
  return n * HOLD_W + (n - 1) * TRAVEL_W;
}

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

/** Progreso de scroll en el que la escena `index` ya ha terminado su gesto. */
export function progressForStep(index: number, steps: number) {
  const i = clamp(index, 0, steps - 1);
  return clamp01((i * (HOLD_W + TRAVEL_W) + HOLD_W * 0.8) / totalWeight(steps));
}

type Tape = {
  camera: number;
  hold: number;
  travel: number;
  from: number;
  to: number;
};

function sampleTape(progress: number, n: number): Tape {
  let pos = clamp01(progress) * totalWeight(n);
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

/** Avance (0–1) dentro de cada paso, para la barra segmentada. */
function stepFill(index: number, tape: Tape) {
  if (index < tape.from) return 1;
  if (index > tape.from) return 0;
  return tape.travel > 0 ? 1 : tape.hold;
}

function hitOf(hits: Partial<Record<SceneId, Point>>, scene: Scene) {
  return hits[scene.id] ?? scene.fallback;
}

function inFilm(index: number, local: Point, camera: number): Point {
  return { x: local.x, y: local.y + (index - camera) * 100 };
}

function fingerAt(scenes: Scene[], tape: Tape, hits: Partial<Record<SceneId, Point>>) {
  if (tape.travel > 0) {
    const point = lerpPoint(
      inFilm(tape.from, hitOf(hits, scenes[tape.from]), tape.camera),
      inFilm(tape.to, hitOf(hits, scenes[tape.to]), tape.camera),
      tape.travel,
    );
    return { point, tap: 0, label: "", visible: 1 - Math.sin(tape.travel * Math.PI) * 0.7 };
  }
  const scene = scenes[tape.from];
  const target = hitOf(hits, scene);
  const move = smoothstep(Math.min(1, tape.hold / 0.4));
  const point = lerpPoint(REST, target, move);
  const tap = scene.tap ? pulse(tape.hold, 0.64, 0.11) : 0;
  const label = scene.tap && tape.hold > 0.3 ? scene.tap : "";
  return { point, tap, label, visible: scene.tap ? 1 : 0.35 };
}

export function DemoApp({
  progress,
  role,
  onRole,
  onJump,
}: {
  progress: number;
  role: Role;
  onRole: (role: Role) => void;
  onJump: (step: number) => void;
}) {
  const scenes = scenesFor(role);
  const tape = sampleTape(progress, scenes.length);
  const shown = tape.travel > 0.5 ? tape.to : tape.from;

  return (
    <div className="grid h-full min-h-0 grid-rows-[auto_auto_minmax(0,1fr)] gap-3 lg:grid-cols-[minmax(0,1fr)_auto] lg:grid-rows-1 lg:gap-14">
      {/* Escritorio: selector e índice de capítulos */}
      <div className="hidden min-h-0 flex-col justify-center lg:flex">
        <p className="text-xs font-semibold uppercase tracking-[0.2em] text-primary">Cómo funciona</p>
        <h2 className="mt-2 font-serif text-4xl font-bold tracking-tight">
          {role === "HOSTELER" ? "Así lo usa un bar." : "Así lo usa un distribuidor."}
        </h2>
        <RolePicker role={role} onRole={onRole} className="mt-5" />
        <ol className="mt-6 space-y-1">
          {scenes.map((item, index) => {
            const active = index === shown;
            const done = index < shown || (active && stepFill(index, tape) >= 1);
            return (
              <li key={item.id}>
                <button
                  type="button"
                  onClick={() => onJump(index)}
                  aria-current={active ? "step" : undefined}
                  className={`group w-full rounded-xl px-3 py-2.5 text-left transition-colors ${
                    active ? "bg-surface shadow-soft" : "hover:bg-surface/60"
                  }`}
                >
                  <span className="flex items-center gap-3">
                    <span
                      className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-[11px] font-semibold ${
                        done ? "bg-primary text-white" : active ? "border-2 border-primary text-primary" : "border border-line text-muted"
                      }`}
                    >
                      {done ? <Icon name="check" className="!text-[14px]" /> : index + 1}
                    </span>
                    <span className={`font-semibold ${active ? "text-ink" : "text-muted group-hover:text-ink"}`}>
                      {item.title}
                    </span>
                  </span>
                  <span
                    className="grid transition-[grid-template-rows,opacity] duration-300"
                    style={{ gridTemplateRows: active ? "1fr" : "0fr", opacity: active ? 1 : 0 }}
                  >
                    <span className="overflow-hidden pl-9 pt-1 text-sm leading-6 text-muted">{item.body}</span>
                  </span>
                </button>
              </li>
            );
          })}
        </ol>
        <p className="mt-5 text-xs text-muted">Desplaza para avanzar, sube para rebobinar o toca un paso.</p>
      </div>

      {/* Móvil: selector y texto del paso */}
      <RolePicker role={role} onRole={onRole} className="mx-auto lg:hidden" />
      <div className="relative h-[6.5rem] lg:hidden" aria-live="polite">
        {scenes.map((item, index) => {
          const opacity = index === shown ? 1 - Math.abs(tape.camera - index) * 1.6 : 0;
          return (
            <div
              key={item.id}
              className="absolute inset-0 flex flex-col justify-end"
              style={{
                opacity: clamp01(opacity),
                transform: `translate3d(0, ${(index - tape.camera) * 18}px, 0)`,
              }}
              aria-hidden={index !== shown}
            >
              <p className="text-[11px] font-semibold uppercase tracking-[0.14em] text-primary">
                Paso {index + 1} de {scenes.length}
              </p>
              <h3 className="mt-1 font-serif text-xl font-semibold leading-tight tracking-tight">{item.title}</h3>
              <p className="mt-1 text-sm leading-5 text-muted">{item.body}</p>
            </div>
          );
        })}
      </div>

      <div className="flex min-h-0 flex-col items-center justify-center gap-2 lg:col-start-2 lg:row-start-1">
        <Phone scenes={scenes} tape={tape} role={role} />
        {/* Móvil: barra segmentada que también sirve para saltar */}
        <div className="flex w-full max-w-[20rem] shrink-0 gap-1.5 lg:hidden">
          {scenes.map((item, index) => (
            <button
              key={item.id}
              type="button"
              onClick={() => onJump(index)}
              aria-label={`Paso ${index + 1}: ${item.title}`}
              className="flex h-6 flex-1 items-center"
            >
              <span className="h-1 w-full overflow-hidden rounded-full bg-line">
                <span className="block h-full rounded-full bg-primary" style={{ width: `${stepFill(index, tape) * 100}%` }} />
              </span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

export function RolePicker({
  role,
  onRole,
  className = "",
}: {
  role: Role;
  onRole: (role: Role) => void;
  className?: string;
}) {
  return (
    <div role="radiogroup" aria-label="Ver la demo como" className={`flex w-full max-w-sm rounded-2xl border border-line bg-surface p-1 ${className}`}>
      {(["HOSTELER", "DISTRIBUTOR"] as const).map((option) => {
        const on = option === role;
        return (
          <button
            key={option}
            type="button"
            role="radio"
            aria-checked={on}
            onClick={() => onRole(option)}
            className={`flex flex-1 items-center justify-center gap-1.5 rounded-xl px-3 py-2 text-sm font-semibold transition-colors ${
              on ? "bg-primary text-white shadow-soft" : "text-muted hover:text-ink"
            }`}
          >
            <Icon name={option === "HOSTELER" ? "storefront" : "local_shipping"} filled={on} className="!text-[18px]" />
            {option === "HOSTELER" ? "Soy hostelero" : "Soy distribuidor"}
          </button>
        );
      })}
    </div>
  );
}

function Phone({ scenes, tape, role }: { scenes: Scene[]; tape: Tape; role: Role }) {
  const filmRef = useRef<HTMLDivElement>(null);
  const hitsRef = useRef<Partial<Record<SceneId, Point>>>({});
  const [hits, setHits] = useState<Partial<Record<SceneId, Point>>>({});
  const finger = fingerAt(scenes, tape, hits);
  const oppsIndex = scenes.findIndex((scene) => scene.id === "opps");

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
  }, [tape.camera, tape.hold]);

  return (
    <div
      aria-hidden
      className="pointer-events-none relative aspect-[9/18.5] h-full max-h-[min(40rem,100%)] min-h-0 w-auto max-w-full rounded-[2.6rem] bg-ink p-[9px] shadow-[0_30px_60px_-20px_rgb(28_25_23/0.45)]"
    >
      <div className="relative flex h-full flex-col overflow-hidden rounded-[2.05rem] bg-paper">
        <div className="flex h-7 shrink-0 items-center justify-between bg-surface px-6 text-[11px] font-semibold">
          <span>9:41</span>
          <span className="absolute left-1/2 top-1.5 h-4 w-16 -translate-x-1/2 rounded-full bg-ink" />
          <span className="flex items-center gap-0.5">
            <Icon name="signal_cellular_alt" className="!text-[14px]" />
            <Icon name="wifi" className="!text-[14px]" />
            <Icon name="battery_full" className="!text-[14px]" />
          </span>
        </div>
        <div ref={filmRef} className="demo-film relative min-h-0 flex-1 overflow-hidden">
          {scenes.map((scene, index) => (
            <div
              key={scene.id}
              data-demo-layer={scene.id}
              className="demo-layer absolute inset-0 bg-paper"
              style={{ transform: `translate3d(0, ${(index - tape.camera) * 100}%, 0)` }}
            >
              <Screen scene={scene} play={playOf(index, tape)} glow={index === tape.from ? finger.tap : 0} />
            </div>
          ))}
          <Notification play={oppsIndex >= 0 && tape.from === oppsIndex && tape.travel === 0 ? tape.hold : -1} />
          <Finger x={finger.point.x} y={finger.point.y} tap={finger.tap} label={finger.label} visible={finger.visible} />
        </div>
        <TabBar role={role} active={scenes[tape.travel > 0.5 ? tape.to : tape.from].nav} />
        <div className="flex h-4 shrink-0 items-center justify-center bg-surface">
          <span className="h-1 w-24 rounded-full bg-ink/80" />
        </div>
      </div>
    </div>
  );
}

function TabBar({ role, active }: { role: Role; active: string }) {
  return (
    <div className="flex shrink-0 justify-around border-t border-line bg-surface px-1 pt-1.5">
      {NAV[role].map((link) => {
        const on = link.label === active;
        return (
          <span key={link.label} className={`flex min-w-0 flex-1 flex-col items-center text-[9px] font-medium ${on ? "text-primary" : "text-muted"}`}>
            <Icon name={link.icon} filled={on} className="!text-[20px]" />
            <span className="max-w-full truncate">{link.label}</span>
          </span>
        );
      })}
    </div>
  );
}

function Notification({ play }: { play: number }) {
  if (play < 0) return null;
  const enter = smoothstep(play / 0.12);
  const leave = smoothstep((play - 0.42) / 0.1);
  const y = -110 + enter * 118 - leave * 118;
  return (
    <div
      className="absolute inset-x-2 top-0 z-20 rounded-2xl border border-line bg-surface/95 p-2.5 shadow-[0_10px_30px_-10px_rgb(28_25_23/0.35)] backdrop-blur"
      style={{ transform: `translate3d(0, ${y}%, 0)` }}
    >
      <div className="flex items-center gap-2">
        <img src="/brand/favicon-64.png" alt="" className="h-5 w-5 rounded-md" />
        <span className="text-[10px] font-semibold uppercase tracking-wider text-muted">Hostely · ahora</span>
      </div>
      <p className="mt-1 text-xs font-semibold">Nueva solicitud de contacto</p>
      <p className="text-[11px] text-muted">Un restaurante de Pontevedra quiere bebidas.</p>
    </div>
  );
}

function Finger({ x, y, tap, label, visible }: { x: number; y: number; tap: number; label: string; visible: number }) {
  const hidden = y < -8 || y > 108 || x < -8 || x > 108;
  return (
    <div
      className="pointer-events-none absolute z-30"
      style={{
        left: `${x}%`,
        top: `${y}%`,
        opacity: hidden ? 0 : visible,
        willChange: "left, top",
      }}
    >
      <span
        className="absolute rounded-full bg-primary/30"
        style={{
          width: 56,
          height: 56,
          opacity: tap,
          transform: `translate(-50%, -50%) scale(${0.4 + tap * 0.9})`,
        }}
      />
      <span
        className="absolute rounded-full border-2 border-white bg-ink/35 shadow-[0_4px_14px_rgb(28_25_23/0.35)]"
        style={{ width: 30, height: 30, transform: `translate(-50%, -50%) scale(${1 - tap * 0.22})` }}
      />
      {label ? (
        <span className="absolute -top-11 left-1/2 -translate-x-1/2 whitespace-nowrap rounded-md bg-ink px-2 py-1 text-[10px] font-semibold text-white">
          {label}
        </span>
      ) : null}
    </div>
  );
}

function Screen({ scene, play, glow }: { scene: Scene; play: number; glow: number }) {
  const { id } = scene;
  if (id === "home") return <HomeScreen glow={glow} />;
  if (id === "need") return <NeedScreen play={play} glow={glow} />;
  if (id === "providers") return <ProvidersScreen glow={glow} />;
  if (id === "ask") return <AskScreen play={play} glow={glow} />;
  if (id === "wait") return <WaitScreen />;
  if (id === "called") return <CalledScreen glow={glow} />;
  if (id === "zones") return <ZonesScreen play={play} glow={glow} />;
  if (id === "opps") return <OppsScreen glow={glow} />;
  if (id === "detail") return <DetailScreen play={play} glow={glow} />;
  return <OpenScreen glow={glow} />;
}

function AppBar({ role }: { role: Role }) {
  return (
    <header className="flex h-10 shrink-0 items-center justify-between border-b border-line bg-surface px-3">
      <BrandMark className="h-6 w-auto max-w-[6.5rem] object-contain object-left" />
      <span
        className={`rounded-full px-2 py-0.5 text-[9px] font-semibold uppercase tracking-wider ${
          role === "HOSTELER" ? "bg-primary-fixed text-primary" : "bg-wait-bg text-wait"
        }`}
      >
        {PEOPLE[role].business}
      </span>
    </header>
  );
}

function ScreenShell({ role, children }: { role: Role; children: ReactNode }) {
  return (
    <div className="flex h-full min-h-0 flex-col bg-paper">
      <AppBar role={role} />
      <div className="min-h-0 flex-1 overflow-hidden px-3.5 py-3">{children}</div>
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
        boxShadow: amount > 0.02 ? `0 0 0 ${4 + amount * 9}px rgb(40 68 52 / ${0.38 * amount})` : undefined,
      }}
    >
      {children}
    </span>
  );
}

function FakeButton({ children, className = "" }: { children: ReactNode; className?: string }) {
  return (
    <span className={`inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-primary px-4 py-2.5 text-[13px] font-semibold text-white ${className}`}>
      {children}
    </span>
  );
}

function Title({ children, sub }: { children: ReactNode; sub?: string }) {
  return (
    <div className="mb-3">
      <p className="font-serif text-[17px] font-semibold leading-tight">{children}</p>
      {sub ? <p className="mt-0.5 text-[11px] text-muted">{sub}</p> : null}
    </div>
  );
}

function HomeScreen({ glow }: { glow: number }) {
  return (
    <ScreenShell role="HOSTELER">
      <Title sub="Restaurante Barria · Pontevedra">Hola, Ana</Title>
      <div className="rounded-2xl border border-line bg-surface p-3">
        <p className="text-[11px] font-semibold text-muted">Necesidades activas</p>
        <p className="font-serif text-3xl font-bold text-primary">0</p>
        <p className="mb-3 text-[11px] text-muted">Publica una y te encontramos proveedor de tu zona.</p>
        <Hit id="home" glow={glow} fill>
          <FakeButton><Icon name="add" className="!text-[18px]" /> Publicar</FakeButton>
        </Hit>
      </div>
      <div className="mt-2.5 grid grid-cols-2 gap-2.5">
        <div className="rounded-2xl border border-line bg-surface px-3 py-2.5">
          <p className="text-[11px] font-semibold text-muted">Proveedores</p>
          <p className="font-serif text-xl font-semibold text-primary">0</p>
        </div>
        <div className="rounded-2xl border border-line bg-surface px-3 py-2.5">
          <p className="text-[11px] font-semibold text-muted">Solicitudes</p>
          <p className="font-serif text-xl font-semibold text-wait">0</p>
        </div>
      </div>
    </ScreenShell>
  );
}

function NeedScreen({ play, glow }: { play: number; glow: number }) {
  const typed = TITLE.slice(0, Math.round(TITLE.length * smoothstep(Math.min(1, play / 0.45))));
  const published = play > 0.68;
  return (
    <ScreenShell role="HOSTELER">
      <Title>Nueva necesidad</Title>
      <div className="rounded-2xl border border-line bg-surface p-3">
        <p className="text-[11px] font-semibold text-muted">Plantilla</p>
        <p className="mt-1 w-fit rounded-full bg-primary-fixed px-2.5 py-1 text-[11px] font-medium text-primary">
          Busco proveedor de bebidas
        </p>
        <p className="mt-3 text-[11px] font-semibold text-muted">Qué necesitas</p>
        <p className="mt-1 min-h-[2.25rem] rounded-lg bg-surface-container px-3 py-2 text-[13px]">
          {typed}
          <span className="ml-px inline-block h-4 w-px translate-y-0.5 bg-primary" style={{ opacity: typed.length < TITLE.length ? 1 : 0 }} />
        </p>
        <p className="mt-3 text-[11px] font-semibold text-muted">Urgencia</p>
        <div className="mt-1 flex gap-1.5 text-[11px]">
          <span className="rounded-full border border-line px-2 py-0.5 text-muted">Sin prisa</span>
          <span className="rounded-full border border-primary bg-primary-fixed px-2 py-0.5 font-semibold text-primary">Este mes</span>
        </div>
        <div className="mt-3">
          <Hit id="need" glow={glow} fill>
            <FakeButton>
              {published ? <><Icon name="check_circle" filled className="!text-[18px]" /> Publicada</> : "Publicar"}
            </FakeButton>
          </Hit>
        </div>
      </div>
    </ScreenShell>
  );
}

const OFFERS = [
  { alias: "Distribuidor de bebidas · Vigo", from: "Desde Vigo", what: "Cerveza, refrescos, vino", days: [0, 2, 4], min: "Sin mínimo", lead: "24 h", rating: "4,8", pick: true },
  { alias: "Distribuidor de bebidas · Pontevedra", from: "Desde Pontevedra", what: "Cerveza y agua", days: [1, 3], min: "Mín. 150 €", lead: "2–3 días", rating: "4,5", pick: false },
  { alias: "Distribuidor de bebidas y 2 más · Vigo", from: "Desde Vigo", what: "Bebidas, café, limpieza", days: [3], min: "Mín. 300 €", lead: "Semanal", rating: "Nuevo", pick: false },
];

function Days({ on }: { on: number[] }) {
  return (
    <span className="flex gap-0.5">
      {["L", "M", "X", "J", "V", "S"].map((day, index) => (
        <span
          key={day}
          className={`flex h-4 w-4 items-center justify-center rounded text-[8px] font-bold ${
            on.includes(index) ? "bg-primary text-white" : "bg-surface-container text-muted/60"
          }`}
        >
          {day}
        </span>
      ))}
    </span>
  );
}

function OfferCard({ offer }: { offer: (typeof OFFERS)[number] }) {
  return (
    <div className={`w-full rounded-2xl border bg-surface p-2.5 ${offer.pick ? "border-primary/40" : "border-line"}`}>
      <div className="flex items-center justify-between gap-2">
        <p className="min-w-0 truncate text-[12px] font-semibold">{offer.what}</p>
        <span className="flex shrink-0 items-center gap-0.5 text-[10px] font-semibold text-muted">
          <Icon name="star" filled className="!text-[12px] text-wait" />
          {offer.rating}
        </span>
      </div>
      <div className="mt-1.5 flex items-center justify-between gap-2">
        <Days on={offer.days} />
        <span className="text-[10px] font-semibold text-ink">{offer.min}</span>
      </div>
      <p className="mt-1 text-[10px] text-muted">{offer.from} · entrega {offer.lead}</p>
    </div>
  );
}

function ProvidersScreen({ glow }: { glow: number }) {
  return (
    <ScreenShell role="HOSTELER">
      <Title sub="3 reparten bebidas en tu zona. El nombre se ve al conectar.">Proveedores</Title>
      <div className="space-y-2">
        {OFFERS.map((offer) =>
          offer.pick ? (
            <Hit key={offer.alias} id="providers" glow={glow} fill>
              <OfferCard offer={offer} />
            </Hit>
          ) : (
            <OfferCard key={offer.alias} offer={offer} />
          ),
        )}
      </div>
      <p className="mt-2.5 flex items-center gap-1 text-[10px] text-muted">
        <Icon name="visibility_off" className="!text-[13px]" />
        Eliges por condiciones, no por marca.
      </p>
    </ScreenShell>
  );
}

function AskScreen({ play, glow }: { play: number; glow: number }) {
  const sent = play > 0.68;
  return (
    <ScreenShell role="HOSTELER">
      <Title sub="Reparte en Pontevedra · ★ 4,8 (23)">Distribuidor de bebidas · Vigo</Title>
      <div className="space-y-1.5 rounded-2xl border border-line bg-surface p-2.5 text-[11px]">
        <p className="flex items-center justify-between"><span className="text-muted">Reparte</span><Days on={OFFERS[0].days} /></p>
        <p className="flex justify-between"><span className="text-muted">Pedido mínimo</span><span className="font-semibold">Sin mínimo</span></p>
        <p className="flex justify-between"><span className="text-muted">Entrega</span><span className="font-semibold">En 24 h</span></p>
      </div>
      <div className="mt-2 grid grid-cols-3 gap-1.5">
        {["Cervezas", "Refrescos", "Vinos"].map((item) => (
          <span key={item} className="rounded-lg bg-surface-container px-2 py-2 text-center text-[10px] font-semibold text-muted">
            {item}
          </span>
        ))}
      </div>
      <p className="mt-2 text-[10px] text-muted">
        <Icon name="lock" className="mr-1 !text-[13px] align-middle" />
        Nombre, catálogo y teléfono, al aceptar. Te quedan 2 de 3 peticiones.
      </p>
      <div className="mt-2.5">
        <Hit id="ask" glow={glow} fill>
          <FakeButton>
            {sent ? <><Icon name="check_circle" filled className="!text-[18px]" /> Interés enviado</> : "Me interesa"}
          </FakeButton>
        </Hit>
      </div>
    </ScreenShell>
  );
}

function WaitScreen() {
  return (
    <ScreenShell role="HOSTELER">
      <Title>
        <span className="flex items-center gap-1.5">
          <Icon name="schedule" className="!text-[20px] text-wait" />
          Esperando respuesta
        </span>
      </Title>
      <div className="rounded-2xl border border-line bg-surface p-3">
        <Badge tone="wait">Interés enviado</Badge>
        <p className="mt-2 font-serif text-[15px] font-semibold">Distribuidor de bebidas · Vigo</p>
        <p className="mt-0.5 text-[12px] text-wait">El móvil no se enseña todavía.</p>
        <div data-demo-hit="wait" className="mt-3 space-y-1.5 rounded-xl border border-dashed border-line bg-surface-bright p-3 text-[12px] text-muted">
          <p>Teléfono · ••• ••• •••</p>
          <p>Email · ••••@••••</p>
        </div>
      </div>
    </ScreenShell>
  );
}

function CalledScreen({ glow }: { glow: number }) {
  return (
    <ScreenShell role="HOSTELER">
      <Title sub="Ahora sí sabes quién es.">Conexión aceptada</Title>
      <div className="rounded-2xl border border-line bg-surface p-3">
        <div className="mb-3 flex items-center justify-between gap-2">
          <p className="font-serif text-[15px] font-semibold">Distribuciones Atlántico</p>
          <Badge tone="ok">Conectado</Badge>
        </div>
        <div className="space-y-2 text-[13px]">
          <p className="flex items-center gap-2">
            <Icon name="person" className="!text-[18px] text-muted" />
            Luis, comercial
          </p>
          <p className="flex items-center gap-2 font-semibold text-primary">
            <Icon name="call" className="!text-[18px] text-muted" />
            986 222 333
          </p>
        </div>
        <div className="mt-3 grid grid-cols-2 gap-2">
          <Hit id="called" glow={glow} fill>
            <FakeButton><Icon name="call" filled className="!text-[18px]" /> Llamar</FakeButton>
          </Hit>
          <span className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-line px-3 py-2.5 text-[13px] font-semibold">
            <Icon name="menu_book" className="!text-[18px]" /> Catálogo
          </span>
        </div>
      </div>
      <p className="mt-3 text-center text-[11px] text-muted">Para ti, Hostely es gratis.</p>
    </ScreenShell>
  );
}

function ZonesScreen({ play, glow }: { play: number; glow: number }) {
  const drawn = smoothstep(play / 0.5);
  const saved = play > 0.68;
  return (
    <ScreenShell role="DISTRIBUTOR">
      <Title sub="Dónde repartes y qué categorías.">Zonas de cobertura</Title>
      <div className="relative h-32 overflow-hidden rounded-2xl border border-line bg-surface-container">
        <svg viewBox="0 0 100 60" className="absolute inset-0 h-full w-full" preserveAspectRatio="none">
          <path d="M0 40 Q20 30 35 38 T70 30 T100 36" fill="none" stroke="#e7e0d4" strokeWidth="1.5" />
          <path d="M10 0 Q25 20 22 60" fill="none" stroke="#e7e0d4" strokeWidth="1.2" />
          <path d="M60 0 Q55 30 72 60" fill="none" stroke="#e7e0d4" strokeWidth="1.2" />
        </svg>
        <div
          className="absolute left-1/2 top-1/2 h-[64%] w-[52%] -translate-x-1/2 -translate-y-1/2 rounded-[46%] border-2 border-primary bg-primary/20"
          style={{ transform: `translate(-50%, -50%) scale(${0.2 + drawn * 0.8})`, opacity: drawn }}
        />
        <span className="absolute left-1/2 top-1/2 h-2.5 w-2.5 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white bg-primary" />
        <span className="absolute bottom-2 left-2 rounded-md bg-surface px-2 py-0.5 text-[10px] font-semibold">Pontevedra</span>
      </div>
      <div className="mt-2 flex items-center justify-between text-[12px]">
        <span>Pontevedra · Bebidas</span>
        <Badge tone={saved ? "ok" : "neutral"}>{saved ? "Activa" : "Borrador"}</Badge>
      </div>
      <div className="mt-3">
        <Hit id="zones" glow={glow} fill>
          <FakeButton>{saved ? <><Icon name="check_circle" filled className="!text-[18px]" /> Guardada</> : "Guardar zona"}</FakeButton>
        </Hit>
      </div>
    </ScreenShell>
  );
}

function OppsScreen({ glow }: { glow: number }) {
  return (
    <ScreenShell role="DISTRIBUTOR">
      <div className="mb-3 flex items-end justify-between gap-2">
        <p className="font-serif text-[17px] font-semibold leading-tight">Oportunidades</p>
        <p className="text-[11px] text-muted">Saldo <span className="font-serif text-base font-semibold text-primary">10</span></p>
      </div>
      <p className="text-[11px] font-semibold text-muted">Piden que les llames</p>
      <div className="mt-1.5">
        <Hit id="opps" glow={glow} fill>
          <div className="w-full rounded-2xl border border-primary/35 bg-surface p-3">
            <div className="flex items-center justify-between gap-2">
              <p className="text-[13px] font-semibold">Restaurante · Pontevedra</p>
              <Badge tone="wait">Privado</Badge>
            </div>
            <p className="mt-1 text-[11px] text-muted">Bebidas · 20 cajas, 2 por semana · este mes</p>
          </div>
        </Hit>
      </div>
      <div className="mt-2 rounded-2xl border border-line bg-surface p-3 opacity-50">
        <p className="text-[13px] font-semibold">Cafetería · Vigo</p>
        <p className="text-[11px] text-muted">Coincide por zona · aún sin interés</p>
      </div>
    </ScreenShell>
  );
}

function DetailScreen({ play, glow }: { play: number; glow: number }) {
  const accepted = play > 0.68;
  return (
    <ScreenShell role="DISTRIBUTOR">
      <div className="mb-1 flex flex-wrap items-center gap-2">
        <p className="font-serif text-[17px] font-semibold leading-tight">
          {accepted ? "Restaurante Barria" : "Restaurante · Pontevedra"}
        </p>
        <Badge tone={accepted ? "ok" : "wait"}>{accepted ? "Conectado" : "Privado"}</Badge>
      </div>
      <p className="text-[12px] text-muted">Bebidas para terraza</p>
      <div className="mt-3 space-y-1.5 rounded-2xl border border-line bg-surface p-3 text-[12px]">
        <p className="flex justify-between"><span className="text-muted">Urgencia</span><span className="font-semibold">Este mes</span></p>
        <p className="flex justify-between"><span className="text-muted">Pedido</span><span className="font-semibold">20 cajas, 2 por semana</span></p>
        <p className="flex justify-between"><span className="text-muted">Productos</span><span className="font-semibold">Cerveza, refrescos</span></p>
        <p className="flex justify-between"><span className="text-muted">Gasto estimado</span><span className="font-semibold">300–1.000 €/mes</span></p>
        <p className="flex justify-between"><span className="text-muted">Compite con</span><span className="font-semibold text-ok">1 proveedor más</span></p>
      </div>
      <div className="mt-3">
        <Hit id="detail" glow={glow} fill>
          <FakeButton>
            {accepted ? (
              <><Icon name="check_circle" filled className="!text-[18px]" /> Conexión aceptada</>
            ) : (
              <>Aceptar <span className="rounded bg-black/20 px-1.5 py-0.5 text-[10px]">1 crédito</span></>
            )}
          </FakeButton>
        </Hit>
      </div>
    </ScreenShell>
  );
}

function OpenScreen({ glow }: { glow: number }) {
  return (
    <ScreenShell role="DISTRIBUTOR">
      <div className="rounded-2xl border border-line bg-surface p-3">
        <div className="mb-3 flex items-center justify-between">
          <p className="font-serif text-[15px] font-semibold">Restaurante Barria</p>
          <Badge tone="ok">Conectado</Badge>
        </div>
        <div className="space-y-2 text-[13px]">
          <p className="flex items-center gap-2">
            <Icon name="person" className="!text-[18px] text-muted" />
            Ana
          </p>
          <p className="flex items-center gap-2 font-semibold text-primary">
            <Icon name="call" className="!text-[18px] text-muted" />
            666 111 222
          </p>
          <p className="flex items-center gap-2 font-semibold text-primary">
            <Icon name="mail" className="!text-[18px] text-muted" />
            contacto@barria.example
          </p>
        </div>
        <div className="mt-3 grid grid-cols-2 gap-2">
          <Hit id="open" glow={glow} fill>
            <FakeButton><Icon name="call" filled className="!text-[18px]" /> Llamar</FakeButton>
          </Hit>
          <span className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-line px-3 py-2.5 text-[13px] font-semibold">
            <Icon name="mail" className="!text-[18px]" /> Email
          </span>
        </div>
      </div>
    </ScreenShell>
  );
}

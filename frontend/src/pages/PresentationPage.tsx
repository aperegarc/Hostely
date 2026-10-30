import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { BrandMark } from "../components/BrandMark";
import { Icon } from "../components/Icon";
import { DemoApp, progressForStep, scenesFor, type DemoRole } from "../marketing/DemoApp";

export function PresentationPage() {
  const { user } = useAuth();
  const appTo = user ? "/app/dashboard" : "/login";
  const [role, setRole] = useState<DemoRole>("HOSTELER");

  const watchAs = (next: DemoRole) => {
    setRole(next);
    document.getElementById("como")?.scrollIntoView({ behavior: "smooth" });
  };

  return (
    <div className="bg-paper text-ink">
      <Nav appTo={appTo} loggedIn={Boolean(user)} />
      <Hero onWatch={watchAs} />
      <Demo role={role} onRole={setRole} />
      <Features />
      <Roles />
      <Credits />
      <Faq />
      <Close appTo={appTo} loggedIn={Boolean(user)} />
      <Footer />
    </div>
  );
}

function Nav({ appTo, loggedIn }: { appTo: string; loggedIn: boolean }) {
  return (
    <header className="sticky top-0 z-40 border-b border-line/80 bg-paper/85 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-5 md:px-8">
        <BrandMark to="/" className="h-9 w-auto max-w-[12rem] object-contain object-left" />
        <nav className="hidden items-center gap-8 text-sm font-semibold text-muted md:flex">
          <a className="hover:text-ink" href="#como">Cómo funciona</a>
          <a className="hover:text-ink" href="#creditos">Créditos</a>
          <a className="hover:text-ink" href="#faq">Preguntas</a>
        </nav>
        <div className="flex items-center gap-2">
          {!loggedIn && (
            <Link to="/login" className="hidden rounded-xl px-3 py-2 text-sm font-semibold text-ink hover:bg-surface-container sm:inline">
              Entrar
            </Link>
          )}
          <Link
            to={loggedIn ? appTo : "/register"}
            className="rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-container"
          >
            {loggedIn ? "Ir al panel" : "Crear cuenta"}
          </Link>
        </div>
      </div>
    </header>
  );
}

function Hero({ onWatch }: { onWatch: (role: DemoRole) => void }) {
  return (
    <section className="relative mx-auto max-w-6xl px-5 pb-12 pt-10 md:px-8 md:pb-20 md:pt-20">
      <div className="grid items-center gap-12 lg:grid-cols-12">
        <div className="lg:col-span-6">
          <p className="text-xs font-semibold uppercase tracking-[0.2em] text-primary">Lanzamiento Vigo–Pontevedra</p>
          <h1 className="mt-4 max-w-xl font-serif text-[2.1rem] font-bold leading-[1.08] tracking-tight md:text-6xl">
            El proveedor paga
            <br />
            cuando el bar ya pidió que le llamen.
          </h1>
          <p className="mt-5 max-w-lg text-base leading-7 text-muted md:text-lg md:leading-8">
            Hostelero gratis. Distribuidor: 1 crédito = 1 cliente cualificado. No es un directorio: es el contacto, en el momento justo.
          </p>
          <p className="mt-8 text-sm font-semibold">Mira cómo funciona para ti:</p>
          <div className="mt-3 grid max-w-md grid-cols-2 gap-3">
            <button
              type="button"
              onClick={() => onWatch("HOSTELER")}
              className="flex flex-col items-start gap-1 rounded-2xl bg-primary px-4 py-3.5 text-left text-white hover:bg-primary-container"
            >
              <Icon name="storefront" filled />
              <span className="text-sm font-semibold">Tengo un bar</span>
              <span className="text-xs text-white/75">Gratis, siempre</span>
            </button>
            <button
              type="button"
              onClick={() => onWatch("DISTRIBUTOR")}
              className="flex flex-col items-start gap-1 rounded-2xl border border-line bg-surface px-4 py-3.5 text-left hover:bg-surface-container"
            >
              <Icon name="local_shipping" filled className="text-primary" />
              <span className="text-sm font-semibold">Soy distribuidor</span>
              <span className="text-xs text-muted">1 crédito = 1 cliente</span>
            </button>
          </div>
        </div>
        <ol className="hidden space-y-3 lg:col-span-6 lg:block">
          <HeroStep n="1" who="Hostelero" title="Publica una necesidad">
            «Bebidas para terraza». Entra en el matching de su punto y categoría.
          </HeroStep>
          <HeroStep n="2" who="Hostelero" title="Marca interés">
            Compara ofertas por condiciones, sin ver marcas. El teléfono de ambos sigue oculto.
          </HeroStep>
          <HeroStep n="3" who="Distribuidor" title="Acepta y aparecen los contactos">
            Paga 1 crédito, o 0 si tiene vitrina. Entonces se ven nombres, móvil y email.
          </HeroStep>
        </ol>
      </div>
    </section>
  );
}

function HeroStep({ n, who, title, children }: { n: string; who: string; title: string; children: string }) {
  return (
    <li className="flex gap-4 rounded-2xl border border-line bg-surface p-5 shadow-soft">
      <span className="font-serif text-2xl font-semibold text-primary">{n}</span>
      <div>
        <p className="text-xs font-semibold uppercase tracking-wider text-muted">{who}</p>
        <p className="mt-0.5 font-serif text-xl font-semibold">{title}</p>
        <p className="mt-1 text-sm leading-6 text-muted">{children}</p>
      </div>
    </li>
  );
}

function Demo({ role, onRole }: { role: DemoRole; onRole: (role: DemoRole) => void }) {
  const ref = useRef<HTMLElement>(null);
  const [progress, setProgress] = useState(0);
  const [reduced, setReduced] = useState(false);
  const steps = scenesFor(role).length;

  useEffect(() => {
    const motion = window.matchMedia("(prefers-reduced-motion: reduce)");
    const syncMotion = () => setReduced(motion.matches);
    syncMotion();
    motion.addEventListener("change", syncMotion);

    const raw = { current: 0 };
    const smooth = { current: 0 };
    const scrolling = { current: true };
    let frame = 0;
    let settle = 0;

    const read = () => {
      const el = ref.current;
      if (!el) return 0;
      const pin = 64;
      const total = el.offsetHeight - window.innerHeight + pin;
      const passed = -el.getBoundingClientRect().top + pin;
      return total > 0 ? Math.min(1, Math.max(0, passed / total)) : 0;
    };

    const tick = () => {
      raw.current = read();
      const ease = motion.matches ? 1 : 0.058;
      smooth.current += (raw.current - smooth.current) * ease;
      const delta = Math.abs(raw.current - smooth.current);
      if (delta < 0.00008) smooth.current = raw.current;
      setProgress(smooth.current);
      if (delta > 0.00008 || scrolling.current) {
        frame = requestAnimationFrame(tick);
      } else {
        frame = 0;
      }
    };

    const kick = () => {
      scrolling.current = true;
      window.clearTimeout(settle);
      settle = window.setTimeout(() => {
        scrolling.current = false;
      }, 140);
      if (!frame) frame = requestAnimationFrame(tick);
    };

    kick();
    window.addEventListener("scroll", kick, { passive: true });
    window.addEventListener("resize", kick);
    return () => {
      cancelAnimationFrame(frame);
      window.clearTimeout(settle);
      window.removeEventListener("scroll", kick);
      window.removeEventListener("resize", kick);
      motion.removeEventListener("change", syncMotion);
    };
  }, []);

  const sectionTop = () => {
    const el = ref.current;
    return el ? el.getBoundingClientRect().top + window.scrollY : 0;
  };

  const jump = (step: number) => {
    const el = ref.current;
    if (!el) return;
    const pin = 64;
    const total = el.offsetHeight - window.innerHeight + pin;
    window.scrollTo({ top: sectionTop() - pin + progressForStep(step, steps) * total });
  };

  const changeRole = (next: DemoRole) => {
    if (next === role) return;
    onRole(next);
    if (ref.current && ref.current.getBoundingClientRect().top < 64) {
      window.scrollTo({ top: sectionTop() - 64 });
    }
    requestAnimationFrame(() => window.dispatchEvent(new Event("scroll")));
  };

  // ~85 vh de scroll por paso: el vídeo de un rol se ve en 4–5 gestos de pulgar.
  const height = reduced ? `${steps * 60 + 100}vh` : `${steps * 85 + 100}vh`;

  return (
    <section id="como" ref={ref} className="relative scroll-mt-16 bg-surface-low" style={{ height }}>
      <div className="sticky top-16 flex h-[calc(100svh-4rem)] flex-col overflow-hidden">
        <div className="mx-auto flex min-h-0 w-full max-w-6xl flex-1 flex-col px-4 py-3 md:px-8 md:py-6">
          <DemoApp progress={progress} role={role} onRole={changeRole} onJump={jump} />
        </div>
      </div>
    </section>
  );
}

function Features() {
  return (
    <section className="mx-auto max-w-6xl px-5 py-24 md:px-8 md:py-32">
      <p className="text-xs font-semibold uppercase tracking-[0.2em] text-primary">Por qué no es un listado</p>
      <h2 className="mt-4 max-w-3xl font-serif text-4xl font-bold tracking-tight md:text-5xl">
        Nadie paga por un negocio que no pidió contacto.
      </h2>
      <div className="mt-16 grid gap-12 md:grid-cols-3">
        <Feature n="01" title="Matching de zona y categoría">
          Cubre el punto del local y reparte esa categoría a ese tipo de establecimiento. Si no, no hay coincidencia.
        </Feature>
        <Feature n="02" title="PII oculta hasta conectar">
          Teléfono y email de ambos se revelan al aceptar. La vitrina enseña la oferta, no el contacto.
        </Feature>
        <Feature n="03" title="Correo a quien ya es cliente">
          Ficha y catálogo, texto editable, a uno o a un grupo. Cada local recibe su propio mensaje.
        </Feature>
      </div>
    </section>
  );
}

function Feature({ n, title, children }: { n: string; title: string; children: string }) {
  return (
    <div>
      <p className="font-serif text-3xl text-primary">{n}</p>
      <h3 className="mt-4 font-serif text-2xl font-semibold">{title}</h3>
      <p className="mt-3 leading-7 text-muted">{children}</p>
    </div>
  );
}

function Roles() {
  return (
    <section className="bg-surface-low py-24 md:py-32">
      <div className="mx-auto grid max-w-6xl gap-6 px-5 md:grid-cols-2 md:px-8">
        <RoleCard icon="storefront" title="Hostelero" price="Gratis">
          Publica necesidades. Ve proveedores de tu zona y ofertas destacadas. Solicita contacto. El teléfono no se enseña hasta que el otro acepta.
        </RoleCard>
        <RoleCard icon="local_shipping" title="Distribuidor" price="1 crédito = 1 cliente">
          Define el escaparate y las zonas. Aceptas solo solicitudes con interés. Destaca 7 días por 10 créditos: esas conexiones van incluidas.
        </RoleCard>
      </div>
    </section>
  );
}

function RoleCard({ icon, title, price, children }: { icon: string; title: string; price: string; children: string }) {
  return (
    <div className="rounded-2xl border border-line bg-surface p-8 shadow-soft">
      <Icon name={icon} filled className="text-3xl text-primary" />
      <h3 className="mt-4 font-serif text-3xl font-semibold">{title}</h3>
      <p className="mt-2 text-sm font-semibold text-primary">{price}</p>
      <p className="mt-4 leading-7 text-muted">{children}</p>
    </div>
  );
}

function Credits() {
  return (
    <section id="creditos" className="mx-auto max-w-6xl px-5 py-24 md:px-8 md:py-32">
      <h2 className="font-serif text-4xl font-bold tracking-tight md:text-5xl">Cómo se paga</h2>
      <p className="mt-4 max-w-2xl text-lg text-muted">
        No hay cuota mensual. El monedero sirve para dos productos distintos.
      </p>
      <div className="mt-12 overflow-hidden rounded-2xl border border-line bg-surface">
        <Row label="Conexión" value="1 crédito" note="Solo si el hostelero ya mostró interés." />
        <Row label="Vitrina destacada" value="10 créditos · 7 días" note="Oferta visible. Conexiones de esa semana a 0." />
        <Row label="Packs" value="desde 29 €" note="Starter 10, Growth 50, Business 100. Pago con tarjeta (Stripe)." />
        <Row label="Hostelero" value="0 €" note="Genera la demanda. Nunca paga por usar Hostely." last />
      </div>
    </section>
  );
}

function Row({ label, value, note, last }: { label: string; value: string; note: string; last?: boolean }) {
  return (
    <div className={`grid gap-2 px-6 py-5 md:grid-cols-12 md:items-baseline ${last ? "" : "border-b border-line"}`}>
      <p className="font-semibold md:col-span-4">{label}</p>
      <p className="font-serif text-xl text-primary md:col-span-4">{value}</p>
      <p className="text-sm text-muted md:col-span-4">{note}</p>
    </div>
  );
}

function Faq() {
  return (
    <section id="faq" className="bg-surface-low py-24 md:py-32">
      <div className="mx-auto max-w-3xl px-5 md:px-8">
        <h2 className="font-serif text-4xl font-bold tracking-tight">Preguntas</h2>
        <div className="mt-10 divide-y divide-line border-y border-line">
          <Item q="¿Hostely vende productos?">
            No. Es un marketplace de contacto. El contrato de suministro lo cierran hostelero y distribuidor.
          </Item>
          <Item q="¿Por qué no veo el nombre del distribuidor?">
            Para que elijas por lo que ofrece (días de reparto, pedido mínimo, plazos, valoración) y no por la marca. Lo ves en cuanto acepta tu solicitud. Puedes pedir contacto a 3 distribuidores por necesidad.
          </Item>
          <Item q="¿Puedo llamar sin conectar?">
            No está pensado. El teléfono no se muestra hasta aceptar la conexión, ni en la vitrina destacada.
          </Item>
          <Item q="¿Qué pasa si el negocio no existe?">
            El distribuidor puede reportarlo. Si un admin lo confirma, se devuelve el crédito gastado.
          </Item>
          <Item q="¿Hay chat?">
            No. Tras conectar, el contacto es teléfono, email o el correo de presentación con catálogo.
          </Item>
          <Item q="¿En qué zona arranca Hostely?">
            En Vigo–Pontevedra. El local y las zonas de reparto tienen que estar en Galicia; no cubrimos el resto de España en este lanzamiento.
          </Item>
        </div>
      </div>
    </section>
  );
}

function Item({ q, children }: { q: string; children: string }) {
  return (
    <details className="group py-5">
      <summary className="cursor-pointer list-none font-serif text-xl font-semibold marker:content-none">
        <span className="flex items-center justify-between gap-4">
          {q}
          <Icon name="expand_more" className="text-muted group-open:rotate-180" />
        </span>
      </summary>
      <p className="mt-3 leading-7 text-muted">{children}</p>
    </details>
  );
}

function Close({ appTo, loggedIn }: { appTo: string; loggedIn: boolean }) {
  return (
    <section className="mx-auto max-w-6xl px-5 py-28 text-center md:px-8 md:py-36">
      <BrandMark className="mx-auto h-14 w-auto max-w-[18rem] object-contain" />
      <h2 className="mt-8 font-serif text-4xl font-bold tracking-tight md:text-6xl">
        ¿Listo para conectar
        <br />
        Vigo y Pontevedra?
      </h2>
      <p className="mx-auto mt-5 max-w-xl text-lg text-muted">1 crédito = 1 cliente que ya pidió contacto.</p>
      <Link
        to={loggedIn ? appTo : "/register"}
        className="mt-10 inline-flex rounded-xl bg-primary px-8 py-3.5 text-sm font-semibold text-white hover:bg-primary-container"
      >
        {loggedIn ? "Ir al panel" : "Crear cuenta gratis"}
      </Link>
    </section>
  );
}

function Footer() {
  return (
    <footer className="border-t border-line bg-surface py-12">
      <div className="mx-auto flex max-w-6xl flex-col gap-6 px-5 text-sm text-muted md:flex-row md:items-center md:justify-between md:px-8">
        <p>© {new Date().getFullYear()} Hostely. Marketplace B2B para profesionales.</p>
        <div className="flex flex-wrap gap-4 font-semibold">
          <Link className="hover:text-primary" to="/legal/aviso">Aviso legal</Link>
          <Link className="hover:text-primary" to="/legal/privacidad">Privacidad</Link>
          <Link className="hover:text-primary" to="/legal/terminos">Términos</Link>
          <Link className="hover:text-primary" to="/legal/cookies">Cookies</Link>
        </div>
      </div>
    </footer>
  );
}

import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { BrandMark } from "../components/BrandMark";
import { Icon } from "../components/Icon";
import { DemoApp } from "../marketing/DemoApp";

export function PresentationPage() {
  const { user } = useAuth();
  const appTo = user ? "/app/dashboard" : "/login";

  return (
    <div className="bg-paper text-ink">
      <Nav appTo={appTo} loggedIn={Boolean(user)} />
      <Hero />
      <Demo />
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

function Hero() {
  return (
    <section className="relative mx-auto max-w-6xl px-5 pb-10 pt-16 md:px-8 md:pt-24">
      <p className="text-xs font-semibold uppercase tracking-[0.2em] text-primary">B2B Hostelería Galicia</p>
      <h1 className="mt-6 max-w-4xl font-serif text-5xl font-bold leading-[1.05] tracking-tight md:text-7xl">
        El cliente,
        <br />
        cuando ya te pidió contacto.
      </h1>
      <p className="mt-6 max-w-xl text-lg leading-8 text-muted md:text-xl">
        Desplaza para ver el recorrido: un ratón recorre las mismas pantallas. Hostelero gratis. Distribuidor paga un crédito solo si hay interés real.
      </p>
      <div className="mt-10 flex flex-wrap gap-3">
        <a href="#como" className="rounded-xl bg-primary px-6 py-3 text-sm font-semibold text-white hover:bg-primary-container">
          Ver cómo funciona
        </a>
        <Link to="/register" className="rounded-xl border border-line bg-surface px-6 py-3 text-sm font-semibold hover:bg-surface-container">
          Crear cuenta real
        </Link>
      </div>
    </section>
  );
}

function Demo() {
  const ref = useRef<HTMLElement>(null);
  const [progress, setProgress] = useState(0);

  useEffect(() => {
    let frame = 0;
    const update = () => {
      const el = ref.current;
      if (!el) return;
      const pin = 64;
      const total = el.offsetHeight - window.innerHeight + pin;
      const passed = -el.getBoundingClientRect().top + pin;
      const next = total > 0 ? Math.min(1, Math.max(0, passed / total)) : 0;
      const rounded = Math.round(next * 1000) / 1000;
      setProgress((prev) => (prev === rounded ? prev : rounded));
    };
    const onScroll = () => {
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(update);
    };
    update();
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", onScroll);
    return () => {
      cancelAnimationFrame(frame);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", onScroll);
    };
  }, []);

  return (
    <section id="como" ref={ref} className="relative h-[1100vh] bg-surface-low">
      <div className="sticky top-16 flex h-[calc(100vh-4rem)] flex-col overflow-hidden">
        <div className="mx-auto flex min-h-0 w-full max-w-6xl flex-1 flex-col px-5 py-3 md:px-8">
          <p className="mb-3 shrink-0 text-sm text-muted">
            Desplaza para reproducir. Sube para ir atrás.
          </p>
          <div className="min-h-0 flex-1">
            <DemoApp progress={progress} />
          </div>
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
          <Item q="¿Puedo llamar sin conectar?">
            No está pensado. El teléfono no se muestra hasta aceptar la conexión, ni en la vitrina destacada.
          </Item>
          <Item q="¿Qué pasa si el negocio no existe?">
            El distribuidor puede reportarlo. Si un admin lo confirma, se devuelve el crédito gastado.
          </Item>
          <Item q="¿Hay chat?">
            No. Tras conectar, el contacto es teléfono, email o el correo de presentación con catálogo.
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
        la hostelería gallega?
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

import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { BrandMark } from "./BrandMark";
import { Icon } from "./Icon";
import { LegalFooter } from "./LegalFooter";

export function AuthLayout({
  variant = "register",
  children,
}: {
  variant?: "login" | "register";
  children: ReactNode;
}) {
  if (variant === "login") {
    return (
      <div className="flex min-h-screen flex-col bg-paper md:flex-row">
        <div className="flex flex-col justify-center px-6 pb-0 pt-8 md:flex-1 md:p-16 lg:px-24">
          <div className="md:mb-12">
            <BrandMark to="/" className="h-12 w-auto max-w-[16rem] object-contain object-left" />
            <div className="mt-4 h-1 w-12 rounded-full bg-primary" />
          </div>
          <h2 className="mb-10 hidden max-w-lg font-serif text-2xl font-semibold text-ink md:block">
            La herramienta definitiva para el profesional de la hostelería en Galicia.
          </h2>
          <ul className="hidden max-w-lg flex-col gap-8 md:flex">
            <ValueLine icon="check_circle" title="Hostelero gratis">
              Acceso al directorio de proveedores de tu zona, sin costes ocultos ni comisiones.
            </ValueLine>
            <ValueLine icon="handshake" title="Distribuidor paga por contacto real">
              Solo gastas un crédito cuando un hostelero ya te pidió contacto y tú aceptas la conexión.
            </ValueLine>
            <ValueLine icon="hub" title="Comunidad HORECA">
              Una red pensada para profesionales de la hostelería gallega.
            </ValueLine>
          </ul>
          <Link className="mt-10 hidden items-center gap-1 md:inline-flex text-sm font-semibold text-primary hover:underline" to="/">
            Ver la web
            <Icon name="arrow_outward" className="text-lg" />
          </Link>
        </div>
        <div className="relative flex flex-1 flex-col items-center px-6 py-8 md:justify-center md:p-16 lg:p-24">
          <div className="pointer-events-none absolute inset-0 bg-surface-low opacity-50 md:hidden" />
          <div className="relative z-10 w-full max-w-[420px]">
            {children}
            <LegalFooter />
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-paper px-5 py-10 md:px-8">
      <main className="mx-auto grid w-full max-w-6xl items-center gap-6 md:grid-cols-2 md:gap-16">
        <div className="flex flex-col gap-6">
          <div>
            <BrandMark to="/" className="mb-6 h-12 w-auto max-w-[16rem] object-contain object-left" />
            <h1 className="font-serif text-3xl font-bold tracking-tight text-primary md:text-[28px] md:leading-9">
              Únete a Hostely
            </h1>
            <p className="mt-3 text-base text-muted md:text-lg">
              La red profesional para la hostelería gallega. Conecta directamente, sin intermediarios.
            </p>
          </div>
          <div className="hidden flex-col gap-4 md:flex">
            <ValuePoint icon="restaurant" title="Hostelero: Encuentra proveedores de tu zona. Es gratis.">
              Accede a un catálogo local de confianza pensado para el día a día del negocio.
            </ValuePoint>
            <ValuePoint icon="local_shipping" title="Distribuidor: Solo pagas cuando un hostelero te ha pedido contacto.">
              Sin cuotas fijas. Un crédito abre un cliente que ya mostró interés.
            </ValuePoint>
            <ValuePoint icon="handshake" title="Comunidad HORECA">
              Una herramienta para profesionales de la hostelería gallega.
            </ValuePoint>
          </div>
        </div>
        <div className="flex flex-col">
          {children}
          <LegalFooter />
        </div>
      </main>
    </div>
  );
}

function ValueLine({ icon, title, children }: { icon: string; title: string; children: string }) {
  return (
    <li className="flex items-start gap-4">
      <Icon name={icon} filled className="mt-1 shrink-0 text-primary" />
      <div>
        <h3 className="text-sm font-semibold text-ink">{title}</h3>
        <p className="mt-1 text-sm text-muted">{children}</p>
      </div>
    </li>
  );
}

function ValuePoint({
  icon,
  title,
  children,
}: {
  icon: string;
  title: string;
  children: string;
}) {
  return (
    <div className="flex items-start gap-4">
      <div className="mt-1 flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-line bg-surface-container shadow-soft">
        <Icon name={icon} filled className="text-lg text-primary" />
      </div>
      <div>
        <h3 className="font-serif text-lg font-semibold text-ink">{title}</h3>
        <p className="mt-1 text-sm text-muted">{children}</p>
      </div>
    </div>
  );
}

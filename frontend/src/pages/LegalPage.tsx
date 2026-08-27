import type { ReactNode } from "react";
import { Link, useParams } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { BrandMark } from "../components/BrandMark";
import { Icon } from "../components/Icon";
import { COOKIE_NOTICE_KEY } from "../legal/storage";

type LegalSlug = "aviso" | "privacidad" | "terminos" | "cookies";

const nav: { slug: LegalSlug; label: string }[] = [
  { slug: "aviso", label: "Aviso legal" },
  { slug: "privacidad", label: "Política de privacidad" },
  { slug: "terminos", label: "Términos de uso" },
  { slug: "cookies", label: "Política de cookies" },
];

const UPDATED = "27 de agosto de 2026";

export function LegalPage() {
  const { slug } = useParams();
  const { user } = useAuth();
  const current: LegalSlug = nav.some((item) => item.slug === slug) ? (slug as LegalSlug) : "aviso";
  const home = user ? "/app/dashboard" : "/";

  return (
    <div className="min-h-screen bg-paper pb-28">
      <header className="sticky top-0 z-40 flex h-16 items-center justify-between border-b border-line bg-surface px-5 shadow-soft md:px-8">
        <BrandMark to={home} className="h-9 w-auto max-w-[12rem] object-contain object-left" />
        <Link className="inline-flex items-center gap-1 text-sm font-semibold text-muted hover:text-ink" to={home}>
          <Icon name="arrow_back" className="text-lg" />
          Volver
        </Link>
      </header>

      <main className="mx-auto flex w-full max-w-6xl flex-col gap-8 px-5 py-8 md:flex-row md:px-8 md:py-12">
        <aside className="w-full shrink-0 md:w-64">
          <div className="sticky top-24 rounded-xl border border-line bg-surface p-4 shadow-soft">
            <h2 className="mb-4 text-xs font-semibold uppercase tracking-wider text-muted">Documentos legales</h2>
            <nav className="flex flex-col gap-1">
              {nav.map((item) => {
                const active = item.slug === current;
                return (
                  <Link
                    key={item.slug}
                    to={`/legal/${item.slug}`}
                    className={`rounded-lg px-3 py-2 text-sm transition-colors ${
                      active
                        ? "border-l-2 border-primary bg-primary-fixed/20 font-semibold text-primary"
                        : "text-muted hover:bg-surface-container"
                    }`}
                  >
                    {item.label}
                  </Link>
                );
              })}
            </nav>
          </div>
        </aside>

        <article className="min-w-0 flex-1 rounded-xl border border-line bg-surface p-6 shadow-soft md:max-w-3xl md:p-10">
          {current === "aviso" && <AvisoDoc />}
          {current === "privacidad" && <PrivacidadDoc />}
          {current === "terminos" && <TerminosDoc />}
          {current === "cookies" && <CookiesDoc />}
          <div className="mt-10 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-6">
            <button
              type="button"
              className="rounded-xl border border-line px-4 py-2 text-sm font-semibold text-ink hover:bg-surface-container"
              onClick={() => window.print()}
            >
              Imprimir documento
            </button>
            <Link className="inline-flex items-center gap-1 text-sm font-semibold text-primary hover:underline" to={home}>
              <Icon name="arrow_back" className="text-base" />
              Volver al inicio
            </Link>
          </div>
        </article>
      </main>

      <footer className="border-t border-line bg-surface py-8 text-center">
        <p className="text-sm text-muted">© {new Date().getFullYear()} Hostely. Documento para profesionales de hostelería.</p>
        <div className="mt-3 flex flex-wrap justify-center gap-4 text-xs font-semibold text-muted">
          {nav.map((item) => (
            <Link key={item.slug} className="hover:text-primary" to={`/legal/${item.slug}`}>
              {item.label}
            </Link>
          ))}
        </div>
      </footer>
    </div>
  );
}

function Title({ children }: { children: ReactNode }) {
  return (
    <header className="mb-8">
      <p className="mb-3 text-xs font-semibold uppercase tracking-widest text-muted">Documentación legal</p>
      <h1 className="font-serif text-3xl font-bold tracking-tight text-ink md:text-[28px] md:leading-9">{children}</h1>
      <p className="mt-2 text-sm italic text-muted">Última actualización: {UPDATED}</p>
    </header>
  );
}

function H({ children }: { children: ReactNode }) {
  return (
    <h2 className="mb-3 mt-8 border-b border-line pb-2 font-serif text-xl font-semibold text-ink">{children}</h2>
  );
}

function P({ children }: { children: ReactNode }) {
  return <p className="mb-4 text-base leading-6 text-on-surface-variant">{children}</p>;
}

function Ul({ items }: { items: ReactNode[] }) {
  return (
    <ul className="mb-4 list-disc space-y-2 pl-6 text-base leading-6 text-on-surface-variant">
      {items.map((item, index) => (
        <li key={index}>{item}</li>
      ))}
    </ul>
  );
}

function AvisoDoc() {
  return (
    <div>
      <Title>Aviso legal</Title>
      <P>
        Este texto es una plantilla operativa de Hostely, no un dictamen jurídico. Antes de un lanzamiento comercial hay
        que sustituir los datos entre corchetes y revisarlo con un abogado en España.
      </P>
      <H>1. Titularidad del servicio</H>
      <P>
        Titular: [Razón social]. NIF/CIF: [NIF]. Domicilio: [dirección completa, Galicia, España]. Email: [email de
        contacto].
      </P>
      <P>
        Hostely es un marketplace B2B que pone en contacto a negocios de hostelería con distribuidores en Galicia. No
        vende los productos de los distribuidores ni interviene en el contrato de suministro entre las partes, salvo las
        reglas de créditos, matching y privacidad descritas en los términos.
      </P>
      <H>2. Contacto</H>
      <P>
        Para ejercer derechos o notificar incidencias: [email de contacto]. En local, el correo de prueba se captura en
        Mailpit y no sale a Internet.
      </P>
    </div>
  );
}

function PrivacidadDoc() {
  return (
    <div>
      <Title>Política de privacidad</Title>
      <P>
        En Hostely tratamos datos de profesionales del sector HORECA para conectar hosteleros y distribuidores. Esta
        política describe qué datos usamos, con qué base y cómo puedes ejercer tus derechos.
      </P>
      <H>1. Responsable del tratamiento</H>
      <P>Responsable: [Razón social], [NIF], [domicilio], [email de privacidad].</P>
      <H>2. Datos que tratamos</H>
      <Ul
        items={[
          <span key="a">
            <strong>Cuenta:</strong> email y contraseña (guardada como hash), rol, fecha de consentimiento RGPD.
          </span>,
          <span key="b">
            <strong>Perfil profesional:</strong> nombre comercial, contacto, teléfono, email de negocio, dirección,
            ubicación aproximada, fotos del local, catálogo PDF, zonas de reparto, categorías.
          </span>,
          <span key="c">
            <strong>Actividad:</strong> necesidades publicadas, coincidencias, interés, conexiones, valoraciones
            numéricas, créditos, vitrina destacada, correos de presentación entre partes ya conectadas, reportes de
            negocio fantasma.
          </span>,
          <span key="d">
            <strong>Técnicos:</strong> token de sesión en tu navegador; en mapas, peticiones de teselas a OpenStreetMap.
            El servidor puede registrar IP y user-agent en logs de seguridad y rate limiting.
          </span>,
        ]}
      />
      <H>3. Protección del contacto (PII)</H>
      <div className="my-6 rounded-xl border border-line bg-surface-low p-5">
        <div className="flex items-start gap-4">
          <Icon name="shield_lock" filled className="mt-1 text-primary" />
          <div>
            <h3 className="mb-2 text-sm font-semibold text-ink">Visibilidad restringida</h3>
            <p className="text-sm text-muted">
              El teléfono, email y dirección del hostelero no se muestran a un distribuidor hasta que este acepta la
              conexión, y solo si el hostelero mostró interés antes. En la vitrina destacada se ve la oferta (titular,
              texto, foto, nombre comercial), no el contacto.
            </p>
          </div>
        </div>
      </div>
      <H>4. Finalidad y base jurídica</H>
      <Ul
        items={[
          "Prestar el matching y la conexión (ejecución de contrato).",
          "Seguridad, prevención de abuso y créditos (interés legítimo).",
          "Avisos de la propia plataforma sobre tu cuenta (contrato).",
          "Envío de ficha comercial entre partes ya conectadas (contrato).",
        ]}
      />
      <P>No hacemos publicidad comportamental ni vendemos listados de contactos.</P>
      <H>5. Conservación y encargados</H>
      <P>
        Conservamos los datos mientras la cuenta esté activa y, después, los plazos legales de facturación y
        reclamaciones. Las fotos y PDF se borran si el usuario los elimina o si se suprime la cuenta.
      </P>
      <P>
        Encargados previstos al publicar: alojamiento [proveedor UE], correo transaccional [proveedor], pagos [Stripe u
        otro, cuando exista]. Habrá contrato de encargo (art. 28 RGPD) con cada uno.
      </P>
      <H>6. Derechos</H>
      <P>
        Acceso, rectificación, supresión, oposición, limitación y portabilidad. En esta fase se atienden escribiendo a
        [email de privacidad]; un administrador puede suspender la cuenta. Reclamación: Agencia Española de Protección
        de Datos (aepd.es). No está dirigido a menores de 18 años.
      </P>
    </div>
  );
}

function TerminosDoc() {
  return (
    <div>
      <Title>Términos de uso</Title>
      <P>
        Al crear una cuenta aceptas estos términos y confirmas que actúas como profesional (hostelero o distribuidor),
        no como consumidor particular, y que tienes 18 años o más.
      </P>
      <H>1. Condiciones de uso</H>
      <Ul
        items={[
          "Hacer un uso lícito de la plataforma.",
          "Proporcionar información veraz y mantenerla actualizada.",
          "No publicar negocios falsos, datos de contacto ajenos, spam, catálogos o fotos sin derechos.",
          "No automatizar peticiones para saturar el servicio.",
        ]}
      />
      <H>2. Cuentas</H>
      <P>
        Hay dos perfiles: hostelero y distribuidor. Eres responsable de tu contraseña. Podemos limitar envíos de correo,
        suspender cuentas y devolver créditos si un reporte de negocio fantasma se confirma.
      </P>
      <H>3. Créditos y conexiones</H>
      <P>
        El hostelero usa la plataforma de forma gratuita. El distribuidor paga créditos para aceptar una conexión solo
        cuando el hostelero ya pidió contacto. Un crédito no garantiza una venta. Destacar en vitrina es otro producto
        del mismo monedero: 7 días de visibilidad de la oferta; las conexiones de esa semana van incluidas.
      </P>
      <P>
        Hostely no es parte de los contratos de suministro entre hosteleros y distribuidores. No asumimos la calidad,
        entrega ni precio de los productos.
      </P>
      <H>4. Contenidos y correo</H>
      <P>
        Las fotos, la bio y el catálogo PDF los publica cada usuario bajo su responsabilidad. Garantizas que tienes
        derecho a usarlos y que no incluyen datos personales de terceros no necesarios.
      </P>
      <P>
        El correo de presentación lo envía el distribuidor a negocios con los que ya tiene conexión. Cada destinatario
        recibe un mensaje individual. Hostely no es responsable del contenido comercial de ese correo.
      </P>
      <H>5. Disponibilidad y fuero</H>
      <P>
        La plataforma se ofrece “tal cual” en esta fase de validación. La disponibilidad no está garantizada. El nombre
        comercial Hostely es provisional. Ley aplicable: España. Fuero: [ciudad], salvo norma imperativa.
      </P>
    </div>
  );
}

function CookiesDoc() {
  return (
    <div>
      <Title>Política de cookies</Title>
      <P>
        Hostely usa almacenamiento en tu navegador para que el servicio funcione. No instalamos cookies de analítica ni
        de publicidad. Esta página describe lo que hay ahora, no un catálogo genérico.
      </P>
      <H>Qué usamos de verdad</H>
      <div className="mb-6 overflow-x-auto rounded-xl border border-line">
        <table className="w-full min-w-[36rem] text-left text-sm">
          <thead className="border-b border-line bg-surface-low">
            <tr>
              <th className="px-4 py-3 font-semibold text-ink">Nombre</th>
              <th className="px-4 py-3 font-semibold text-ink">Tipo</th>
              <th className="px-4 py-3 font-semibold text-ink">Para qué</th>
              <th className="px-4 py-3 font-semibold text-ink">Caduca</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-line">
            <CookieRow
              name="token"
              kind="localStorage · técnica"
              purpose="JWT de sesión. Sin esto no puedes entrar a tu cuenta."
              duration="Hasta que cierras sesión o lo borras"
            />
            <CookieRow
              name="user"
              kind="localStorage · técnica"
              purpose="Caché del email y rol para pintar la interfaz sin pedirlos otra vez."
              duration="Hasta que cierras sesión o lo borras"
            />
            <CookieRow
              name={COOKIE_NOTICE_KEY}
              kind="localStorage · técnica"
              purpose="Recordar que ya viste este aviso, para no mostrarlo en cada página."
              duration="Hasta que lo borras"
            />
          </tbody>
        </table>
      </div>
      <div className="mb-6 rounded-xl border border-line bg-surface-low p-4">
        <div className="flex items-start gap-3">
          <Icon name="info" className="mt-0.5 text-muted" />
          <p className="text-sm text-muted">
            El backend no envía cookies HTTP (no hay cookie de sesión, ni de tracking). Si desactivas el almacenamiento
            del sitio, tendrás que volver a iniciar sesión.
          </p>
        </div>
      </div>
      <H>Terceros (no son cookies nuestras)</H>
      <Ul
        items={[
          <span key="fonts">
            <strong>Google Fonts</strong> (fonts.googleapis.com / fonts.gstatic.com): carga Inter y Source Serif 4, y
            los iconos Material. No es analítica. Google puede ver tu IP. No usamos Google Analytics ni anuncios.
          </span>,
          <span key="osm">
            <strong>OpenStreetMap</strong>: al editar el mapa de zona o la ubicación del local se piden teselas a
            tile.openstreetmap.org. No guardamos cookies de mapa; OSM puede registrar la petición.
          </span>,
        ]}
      />
      <H>Consentimiento</H>
      <P>
        Las piezas técnicas (sesión) son necesarias para el servicio que pides al iniciar sesión (art. 22.2 LSSI-CE).
        El aviso “Entendido” informa; no hay que rechazarlas para usar la cuenta. Si más adelante añadimos estadística o
        marketing, pediremos consentimiento previo y podrás rechazarlas.
      </P>
      <P>
        Puedes borrar el almacenamiento del sitio desde la configuración del navegador. Eso cierra la sesión y vuelve a
        mostrar el aviso.
      </P>
    </div>
  );
}

function CookieRow({
  name,
  kind,
  purpose,
  duration,
}: {
  name: string;
  kind: string;
  purpose: string;
  duration: string;
}) {
  return (
    <tr>
      <td className="px-4 py-3 align-top font-mono text-xs text-primary">{name}</td>
      <td className="px-4 py-3 align-top text-muted">{kind}</td>
      <td className="px-4 py-3 align-top text-muted">{purpose}</td>
      <td className="px-4 py-3 align-top text-muted">{duration}</td>
    </tr>
  );
}

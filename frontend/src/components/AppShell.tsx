import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { BrandMark } from "./BrandMark";
import { Icon } from "./Icon";
import { LegalFooter } from "./LegalFooter";

const hostelerLinks = [
  { to: "/app/dashboard", label: "Inicio", icon: "home" },
  { to: "/app/needs", label: "Necesidades", icon: "list_alt" },
  { to: "/app/matches", label: "Proveedores", icon: "local_shipping" },
  { to: "/app/profile", label: "Negocio", icon: "storefront" },
] as const;

const distributorLinks = [
  { to: "/app/dashboard", label: "Inicio", icon: "home" },
  { to: "/app/opportunities", label: "Oportunidades", short: "Contactos", icon: "handshake" },
  { to: "/app/mail", label: "Correos", icon: "mail" },
  { to: "/app/coverage", label: "Zonas", icon: "map" },
  { to: "/app/profile", label: "Escaparate", icon: "storefront" },
  { to: "/app/credits", label: "Créditos", icon: "toll" },
  { to: "/app/ads", label: "Vitrina", icon: "campaign" },
] as const;

const adminLinks = [
  { to: "/app/admin/users", label: "Usuarios", icon: "group" },
  { to: "/app/admin/reports", label: "Reportes", icon: "flag" },
  { to: "/app/admin/needs", label: "Necesidades", icon: "list_alt" },
  { to: "/app/admin/matches", label: "Conexiones", icon: "hub" },
  { to: "/app/admin/credits", label: "Créditos", icon: "toll" },
  { to: "/app/admin/funnel", label: "Embudo", icon: "monitoring" },
] as const;

export function AppShell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const links =
    user?.role === "HOSTELER"
      ? hostelerLinks
      : user?.role === "DISTRIBUTOR"
        ? distributorLinks
        : adminLinks;
  // En móvil caben 4 pestañas; el resto va al menú «Más».
  const bottomLinks = links.length > 5 ? links.slice(0, 4) : links;
  const moreLinks = links.length > 5 ? links.slice(4) : [];
  const [moreOpen, setMoreOpen] = useState(false);
  const moreActive = moreLinks.some((link) => location.pathname.startsWith(link.to));
  const fullBleed = location.pathname === "/app/coverage";
  const hideBottom = /\/app\/(opportunities|matches)\/[^/]+$/.test(location.pathname);
  const showBottom = !hideBottom && Boolean(user);

  useEffect(() => {
    setMoreOpen(false);
  }, [location.pathname]);

  const signOut = () => {
    void logout().then(() => navigate("/login"));
  };

  return (
    <div className={`min-h-screen bg-paper ${showBottom ? "pb-[calc(4.5rem+env(safe-area-inset-bottom))] md:pb-0" : ""}`}>
      <header className="sticky top-0 z-40 flex h-14 items-center justify-between border-b border-line bg-surface/95 px-4 pt-[env(safe-area-inset-top)] shadow-soft backdrop-blur md:h-16 md:px-8">
        <div className="flex items-center gap-8">
          <BrandMark to="/app/dashboard" className="h-8 w-auto max-w-[10rem] object-contain object-left md:h-9 md:max-w-[11.5rem]" />
          <nav className="hidden h-16 items-center gap-6 md:flex">
            {links.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={({ isActive }) =>
                  `flex h-full items-center text-sm font-semibold transition-colors ${
                    isActive
                      ? "border-b-2 border-primary text-primary"
                      : "text-muted hover:text-ink"
                  }`
                }
              >
                {link.label}
              </NavLink>
            ))}
          </nav>
        </div>
        <div className="flex items-center gap-1">
          <span className="hidden max-w-48 truncate text-sm text-muted lg:inline">{user?.email}</span>
          <button
            type="button"
            className="rounded-full p-2 text-muted hover:bg-surface-container"
            aria-label="Salir"
            onClick={signOut}
          >
            <Icon name="logout" />
          </button>
        </div>
      </header>
      <main className={fullBleed ? "" : "mx-auto max-w-6xl px-4 py-5 md:px-8 md:py-8"}>
        <Outlet />
        {!fullBleed && <LegalFooter />}
      </main>
      {showBottom && (
        <nav
          aria-label="Navegación principal"
          className="fixed bottom-0 left-0 z-50 flex w-full justify-around border-t border-line bg-surface/95 px-1 pb-[env(safe-area-inset-bottom)] pt-1 shadow-[0_-4px_20px_rgb(28_25_23/0.06)] backdrop-blur md:hidden"
        >
          {bottomLinks.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) =>
                `flex min-h-14 min-w-0 flex-1 flex-col items-center justify-center rounded-lg px-1 text-[11px] font-medium ${
                  isActive ? "text-primary" : "text-muted"
                }`
              }
            >
              {({ isActive }) => (
                <>
                  <span className={`mb-0.5 flex h-7 w-12 items-center justify-center rounded-full ${isActive ? "bg-primary-fixed" : ""}`}>
                    <Icon name={link.icon} filled={isActive} className="!text-[22px]" />
                  </span>
                  <span className="max-w-full truncate">{"short" in link ? link.short : link.label}</span>
                </>
              )}
            </NavLink>
          ))}
          {moreLinks.length > 0 && (
            <button
              type="button"
              onClick={() => setMoreOpen(true)}
              aria-haspopup="dialog"
              aria-expanded={moreOpen}
              className={`flex min-h-14 min-w-0 flex-1 flex-col items-center justify-center rounded-lg px-1 text-[11px] font-medium ${
                moreActive ? "text-primary" : "text-muted"
              }`}
            >
              <span className={`mb-0.5 flex h-7 w-12 items-center justify-center rounded-full ${moreActive ? "bg-primary-fixed" : ""}`}>
                <Icon name="menu" className="!text-[22px]" />
              </span>
              Más
            </button>
          )}
        </nav>
      )}
      {moreOpen && (
        <div className="fixed inset-0 z-[60] md:hidden" role="dialog" aria-modal="true" aria-label="Más opciones">
          <button
            type="button"
            aria-label="Cerrar"
            className="absolute inset-0 bg-ink/40"
            onClick={() => setMoreOpen(false)}
          />
          <div className="sheet-up absolute inset-x-0 bottom-0 rounded-t-3xl bg-surface px-4 pb-[calc(1rem+env(safe-area-inset-bottom))] pt-3 shadow-[0_-10px_40px_rgb(28_25_23/0.2)]">
            <span className="mx-auto mb-3 block h-1 w-10 rounded-full bg-line" />
            <p className="truncate px-2 text-xs text-muted">{user?.email}</p>
            <div className="mt-2 grid grid-cols-3 gap-2">
              {moreLinks.map((link) => (
                <NavLink
                  key={link.to}
                  to={link.to}
                  className={({ isActive }) =>
                    `flex flex-col items-center gap-1 rounded-2xl border px-2 py-3 text-xs font-semibold ${
                      isActive ? "border-primary bg-primary-fixed text-primary" : "border-line text-ink"
                    }`
                  }
                >
                  <Icon name={link.icon} className="text-primary" />
                  {link.label}
                </NavLink>
              ))}
            </div>
            <button
              type="button"
              onClick={signOut}
              className="mt-3 flex w-full items-center justify-center gap-2 rounded-2xl border border-line py-3 text-sm font-semibold text-muted"
            >
              <Icon name="logout" className="!text-[20px]" />
              Cerrar sesión
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

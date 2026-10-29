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
  { to: "/app/opportunities", label: "Oportunidades", icon: "handshake" },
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
  const bottomLinks = user?.role === "HOSTELER"
    ? hostelerLinks
    : user?.role === "DISTRIBUTOR"
      ? distributorLinks.slice(0, 4)
      : adminLinks;
  const fullBleed = location.pathname === "/app/coverage";
  const hideBottom = /\/app\/(opportunities|matches)\/[^/]+$/.test(location.pathname);
  const showBottom = !hideBottom && (user?.role === "HOSTELER" || user?.role === "DISTRIBUTOR");

  return (
    <div className={`min-h-screen bg-paper ${showBottom ? "pb-20 md:pb-0" : ""}`}>
      <header className="sticky top-0 z-40 flex h-16 items-center justify-between border-b border-line bg-surface px-5 shadow-soft md:px-8">
        <div className="flex items-center gap-8">
          <BrandMark to="/app/dashboard" className="h-9 w-auto max-w-[11.5rem] object-contain object-left" />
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
            onClick={() => {
              void logout().then(() => navigate("/login"));
            }}
          >
            <Icon name="logout" />
          </button>
        </div>
      </header>
      <main className={fullBleed ? "" : "mx-auto max-w-6xl px-5 py-6 md:px-8 md:py-8"}>
        <Outlet />
        {!fullBleed && <LegalFooter />}
      </main>
      {showBottom && (
        <nav className="fixed bottom-0 left-0 z-50 flex w-full justify-around rounded-t-xl border-t border-line bg-surface px-2 py-2 shadow-soft md:hidden">
          {bottomLinks.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) =>
                `flex min-w-14 flex-col items-center rounded-lg p-2 text-[11px] font-medium ${
                  isActive ? "text-primary" : "text-muted"
                }`
              }
            >
              {({ isActive }) => (
                <>
                  <Icon name={link.icon} filled={isActive} className="mb-0.5" />
                  {link.label}
                </>
              )}
            </NavLink>
          ))}
        </nav>
      )}
    </div>
  );
}

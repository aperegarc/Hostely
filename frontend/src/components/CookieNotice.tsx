import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { acknowledgeCookieNotice, hasAcknowledgedCookieNotice } from "../legal/storage";
import { Icon } from "./Icon";

export function CookieNotice() {
  const location = useLocation();
  const [visible, setVisible] = useState(() => !hasAcknowledgedCookieNotice());

  if (location.pathname === "/" || location.pathname === "/presentacion") return null;
  if (!visible) return null;

  function accept() {
    acknowledgeCookieNotice();
    setVisible(false);
  }

  return (
    <div className="fixed inset-x-0 bottom-[calc(4.5rem+env(safe-area-inset-bottom))] z-[45] px-4 pb-3 md:bottom-0 md:px-6 md:pb-4">
      <div className="mx-auto flex max-w-4xl flex-col gap-4 rounded-xl border border-line bg-surface p-4 shadow-soft md:flex-row md:items-center md:p-5">
        <div className="flex items-start gap-3">
          <Icon name="cookie" className="mt-0.5 shrink-0 text-primary" />
          <p className="text-sm text-muted">
            Usamos almacenamiento técnico para mantenerte identificado. No hay cookies de analítica ni de publicidad.
            {location.pathname !== "/legal/cookies" && (
              <>
                {" "}
                <Link className="font-semibold text-primary hover:underline" to="/legal/cookies">
                  Ver detalle
                </Link>
              </>
            )}
          </p>
        </div>
        <button
          type="button"
          className="shrink-0 rounded-xl bg-primary px-5 py-2.5 text-sm font-semibold text-white hover:bg-primary-container"
          onClick={accept}
        >
          Entendido
        </button>
      </div>
    </div>
  );
}

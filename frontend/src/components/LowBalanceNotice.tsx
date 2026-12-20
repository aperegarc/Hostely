import { Link } from "react-router-dom";
import { balanceLevel } from "../lib/credits";
import { Icon } from "./Icon";

/** Nudges a distributor to top up before the wallet runs dry, so requests are not missed. */
export function LowBalanceNotice({
  balance,
  unlockCost,
  freeUnlocks = false,
  showLink = true,
}: {
  balance: number | null | undefined;
  unlockCost: number;
  freeUnlocks?: boolean;
  showLink?: boolean;
}) {
  const level = freeUnlocks ? "ok" : balanceLevel(balance, unlockCost);
  if (level === "ok") return null;

  const left = unlockCost > 0 ? Math.floor((balance ?? 0) / unlockCost) : 0;
  const message =
    level === "empty"
      ? "Te has quedado sin créditos: no podrás aceptar nuevas solicitudes de contacto."
      : `Te ${left === 1 ? "queda 1 conexión" : `quedan ${left} conexiones`} por aceptar. Recarga para no perder solicitudes.`;

  return (
    <div
      role="status"
      className={`flex flex-wrap items-center gap-3 rounded-lg border px-4 py-3 text-sm ${
        level === "empty" ? "border-danger/20 bg-danger-bg text-danger" : "border-wait/20 bg-wait-bg text-wait"
      }`}
    >
      <Icon name="toll" className="text-lg" />
      <span className="flex-1">{message}</span>
      {showLink && (
        <Link to="/app/credits" className="font-semibold underline">
          Comprar créditos
        </Link>
      )}
    </div>
  );
}

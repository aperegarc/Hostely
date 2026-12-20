import { useAuth } from "../auth/AuthContext";

/** Franja arriba del todo en las cuentas de demostración, para que nadie tome sus negocios por reales. */
export function DemoBanner() {
  const { user } = useAuth();
  if (!user?.demo) return null;
  return (
    <div className="bg-ink px-4 py-1.5 text-center text-xs font-medium text-white">
      Cuenta de demostración · los negocios y datos que ves son ficticios
    </div>
  );
}

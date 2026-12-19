import { DEMO_MODE } from "../lib/demo";

/** Franja fina arriba del todo en la demo pública, para que nadie la confunda con la app real. */
export function DemoBanner() {
  if (!DEMO_MODE) return null;
  return (
    <div className="bg-ink px-4 py-1.5 text-center text-xs font-medium text-white">
      Demostración de Hostely · todos los negocios y datos son ficticios
    </div>
  );
}

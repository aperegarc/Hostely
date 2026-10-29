import { useState, type FormEvent } from "react";
import { api, errorMessage } from "../api/client";
import { ErrorBanner, Field, PrimaryButton, inputClass } from "./ui";

export function InviteDistributorCard({ compact = false }: { compact?: boolean }) {
  const [email, setEmail] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setBusy(true);
    try {
      await api("/hostelries/me/invites", {
        method: "POST",
        body: JSON.stringify({ email }),
      });
      setSent(true);
      setEmail("");
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar la invitación"));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className={`rounded-xl border border-line bg-surface ${compact ? "p-4" : "p-6"} shadow-soft`}>
      <h3 className="font-serif text-lg font-semibold text-ink">¿Conoces a un proveedor?</h3>
      <p className="mt-1 text-sm text-muted">
        Si nadie cubre tu zona todavía, invítale por correo. Se registra como distribuidor y entra en el matching.
      </p>
      {sent ? (
        <p className="mt-4 text-sm font-medium text-ok">Invitación enviada. Si no llega, que revise spam o Mailpit en local.</p>
      ) : (
        <form className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end" onSubmit={onSubmit}>
          <div className="min-w-0 flex-1">
            <ErrorBanner message={error} />
            <Field label="Email del proveedor">
              <input
                className={inputClass}
                type="email"
                required
                value={email}
                placeholder="proveedor@empresa.com"
                onChange={(e) => setEmail(e.target.value)}
              />
            </Field>
          </div>
          <PrimaryButton type="submit" disabled={busy}>
            Invitar
          </PrimaryButton>
        </form>
      )}
    </div>
  );
}

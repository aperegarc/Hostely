import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { Card, ErrorBanner, PrimaryButton, SecondaryButton } from "./ui";

export function AccountPrivacyCard() {
  const { endSession } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function exportData() {
    setError(null);
    try {
      const data = await api<Record<string, unknown>>("/account/export");
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = "hostely-datos.json";
      link.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(errorMessage(err, "No se pudieron exportar los datos."));
    }
  }

  async function deleteAccount() {
    if (!window.confirm("Esto elimina tu cuenta y los datos personales. No se puede deshacer. ¿Continuar?")) {
      return;
    }
    setError(null);
    setBusy(true);
    try {
      await api("/account", { method: "DELETE" });
      endSession();
      navigate("/", { replace: true });
    } catch (err) {
      setBusy(false);
      setError(errorMessage(err, "No se pudo borrar la cuenta."));
    }
  }

  return (
    <Card>
      <h2 className="font-serif text-lg font-semibold">Privacidad y cuenta</h2>
      <p className="mt-1 text-sm text-muted">
        Puedes descargar una copia de tus datos (RGPD) o dar de baja la cuenta. La baja anonimiza el perfil y cierra
        la sesión.
      </p>
      <ErrorBanner message={error} />
      <div className="mt-4 flex flex-wrap gap-2">
        <SecondaryButton type="button" onClick={() => void exportData()}>
          Descargar mis datos
        </SecondaryButton>
        <PrimaryButton type="button" disabled={busy} onClick={() => void deleteAccount()}>
          Borrar cuenta
        </PrimaryButton>
      </div>
    </Card>
  );
}

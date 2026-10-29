import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import type { AuthResponse } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { AuthLayout } from "../components/AuthLayout";
import { ErrorBanner, Field, Form, PrimaryButton, inputClass } from "../components/ui";

export function VerifyEmailPage() {
  const { acceptSession } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const token = params.get("token")?.trim() ?? "";
  const emailFromQuery = params.get("email") ?? "";
  const [email, setEmail] = useState(emailFromQuery);
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(
    token ? "Confirmando tu correo…" : "Revisa tu bandeja (o Mailpit en local) y abre el enlace de confirmación.",
  );
  const [busy, setBusy] = useState(Boolean(token));

  useEffect(() => {
    if (!token) return;
    let cancelled = false;
    api<AuthResponse>("/auth/verify-email", {
      method: "POST",
      body: JSON.stringify({ token }),
    })
      .then((response) => {
        if (cancelled) return;
        acceptSession(response.user);
        navigate("/app/profile", { replace: true });
      })
      .catch((err) => {
        if (cancelled) return;
        setBusy(false);
        setInfo(null);
        setError(errorMessage(err, "El enlace no es válido o ya caducó. Pide otro correo de confirmación."));
      });
    return () => {
      cancelled = true;
    };
  }, [token, acceptSession, navigate]);

  async function resend(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setInfo(null);
    try {
      await api("/auth/resend-verification", {
        method: "POST",
        body: JSON.stringify({ email }),
      });
      setInfo("Si esa cuenta existe y aún no está confirmada, te hemos enviado un correo nuevo.");
    } catch (err) {
      setError(errorMessage(err, "No se pudo reenviar el correo."));
    }
  }

  return (
    <AuthLayout variant="login">
      <div className="relative z-10 w-full max-w-[420px] rounded-xl border border-line bg-surface p-8 shadow-soft md:p-10">
        <h2 className="mb-2 text-center font-serif text-xl font-semibold text-primary">Confirma tu correo</h2>
        <p className="mb-6 text-center text-sm text-muted">
          Sin confirmar el email no puedes entrar al portal.
        </p>
        {busy && <p className="mb-4 text-sm text-muted">Un momento…</p>}
        <ErrorBanner message={error} />
        {info && <p className="mb-4 rounded-md bg-ok-bg px-3 py-2 text-sm text-ok">{info}</p>}
        {!token && (
          <Form onSubmit={resend}>
            <Field label="Correo electrónico">
              <input
                className={inputClass}
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </Field>
            <PrimaryButton type="submit" className="w-full py-3">Reenviar confirmación</PrimaryButton>
          </Form>
        )}
        <p className="mt-6 text-center text-sm text-muted">
          ¿Ya confirmaste?{" "}
          <Link className="font-semibold text-primary hover:underline" to="/login">
            Inicia sesión
          </Link>
        </p>
      </div>
    </AuthLayout>
  );
}

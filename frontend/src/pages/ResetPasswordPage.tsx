import { useState, type FormEvent } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { AuthLayout } from "../components/AuthLayout";
import { ErrorBanner, Field, Form, PrimaryButton, inputClass } from "../components/ui";

export function ResetPasswordPage() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const token = params.get("token")?.trim() ?? "";
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(
    token ? null : "Falta el enlace de restablecimiento. Pide uno nuevo desde el acceso.",
  );

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    try {
      await api("/auth/reset-password", {
        method: "POST",
        body: JSON.stringify({ token, password }),
      });
      navigate("/login", { replace: true });
    } catch (err) {
      setError(errorMessage(err, "El enlace no es válido o ya caducó."));
    }
  }

  return (
    <AuthLayout variant="login">
      <div className="relative z-10 w-full max-w-[420px] rounded-xl border border-line bg-surface p-8 shadow-soft md:p-10">
        <h2 className="mb-2 text-center font-serif text-xl font-semibold text-primary">Nueva contraseña</h2>
        <p className="mb-6 text-center text-sm text-muted">Elige una contraseña de al menos 8 caracteres.</p>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          <Field label="Contraseña nueva">
            <input
              className={inputClass}
              type="password"
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              disabled={!token}
            />
          </Field>
          <PrimaryButton type="submit" className="w-full py-3" disabled={!token}>
            Guardar y entrar
          </PrimaryButton>
        </Form>
        <p className="mt-6 text-center text-sm text-muted">
          <Link className="font-semibold text-primary hover:underline" to="/forgot">
            Pedir un enlace nuevo
          </Link>
        </p>
      </div>
    </AuthLayout>
  );
}

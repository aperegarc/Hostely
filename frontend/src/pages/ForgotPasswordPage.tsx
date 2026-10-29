import { useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { AuthLayout } from "../components/AuthLayout";
import { ErrorBanner, Field, Form, PrimaryButton, inputClass } from "../components/ui";

export function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setInfo(null);
    try {
      await api("/auth/forgot-password", {
        method: "POST",
        body: JSON.stringify({ email }),
      });
      setInfo("Si esa cuenta existe, te hemos enviado un enlace para elegir una contraseña nueva. Revisa también la carpeta de spam.");
    } catch (err) {
      setError(errorMessage(err, "No se pudo enviar el correo."));
    }
  }

  return (
    <AuthLayout variant="login">
      <div className="relative z-10 w-full max-w-[420px] rounded-xl border border-line bg-surface p-8 shadow-soft md:p-10">
        <h2 className="mb-2 text-center font-serif text-xl font-semibold text-primary">¿Has olvidado la contraseña?</h2>
        <p className="mb-6 text-center text-sm text-muted">
          Te enviamos un enlace. Caduca en dos horas.
        </p>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          {info && <p className="rounded-md bg-ok-bg px-3 py-2 text-sm text-ok">{info}</p>}
          <Field label="Correo electrónico">
            <input
              className={inputClass}
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </Field>
          <PrimaryButton type="submit" className="w-full py-3">Enviar enlace</PrimaryButton>
        </Form>
        <p className="mt-6 text-center text-sm text-muted">
          <Link className="font-semibold text-primary hover:underline" to="/login">
            Volver al acceso
          </Link>
        </p>
      </div>
    </AuthLayout>
  );
}

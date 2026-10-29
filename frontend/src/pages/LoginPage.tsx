import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { AuthLayout } from "../components/AuthLayout";
import { Icon } from "../components/Icon";
import { ErrorBanner, Field, Form, PrimaryButton, inputClass } from "../components/ui";

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    try {
      const user = await login(email, password);
      navigate(user.role === "ADMIN" ? "/app/admin/users" : "/app/dashboard");
    } catch (err) {
      if (err instanceof ApiError && err.status === 403 && !err.body?.code?.startsWith("EMAIL")) {
        setError("Esta cuenta está suspendida.");
      } else {
        setError(errorMessage(err, "No se pudo iniciar sesión"));
      }
    }
  }

  return (
    <AuthLayout variant="login">
      <div className="relative z-10 w-full max-w-[420px] rounded-xl border border-line bg-surface p-8 shadow-soft md:p-10">
        <div className="mb-8 text-center">
          <h2 className="mb-2 font-serif text-xl font-semibold text-primary">Acceso al Portal</h2>
          <p className="text-sm text-muted">Introduce tus credenciales para continuar.</p>
        </div>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          <Field label="Correo electrónico">
            <div className="relative">
              <Icon name="mail" className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-xl text-muted" />
              <input
                className={`${inputClass} pl-10`}
                type="email"
                placeholder="tu@correo.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
          </Field>
          <Field label="Contraseña">
            <div className="relative">
              <Icon name="lock" className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-xl text-muted" />
              <input
                className={`${inputClass} pl-10`}
                type="password"
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>
          </Field>
          <PrimaryButton type="submit" className="mt-2 w-full py-3">Iniciar sesión</PrimaryButton>
        </Form>
        <div className="mt-4 text-center">
          <Link className="text-sm font-semibold text-primary hover:underline" to="/forgot">
            ¿Has olvidado la contraseña?
          </Link>
        </div>
        <div className="mt-6 border-t border-line pt-6 text-center">
          <p className="text-sm text-muted">
            ¿Aún no formas parte de la red?{" "}
            <Link className="font-semibold text-primary hover:underline" to="/register">
              Regístrate aquí
            </Link>
          </p>
        </div>
      </div>
    </AuthLayout>
  );
}

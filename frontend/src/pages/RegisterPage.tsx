import { useState, type FormEvent } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { errorMessage } from "../api/client";
import type { Role } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { AuthLayout } from "../components/AuthLayout";
import { DEMO_MODE } from "../lib/demo";
import { Icon } from "../components/Icon";
import { ErrorBanner, Field, Form, PrimaryButton, inputClass } from "../components/ui";

export function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const invitedRole = params.get("role") === "DISTRIBUTOR" ? "DISTRIBUTOR" : "HOSTELER";
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<Role>(invitedRole);
  const [gdpr, setGdpr] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    try {
      const response = await register(email, password, role, gdpr);
      if (response.verificationRequired) {
        navigate(`/verify?email=${encodeURIComponent(email)}`);
        return;
      }
      navigate("/app/profile");
    } catch (err) {
      setError(errorMessage(err, "No se pudo registrar"));
    }
  }

  if (DEMO_MODE) {
    return (
      <AuthLayout variant="register">
        <div className="mx-auto w-full max-w-xl rounded-xl border border-line bg-surface p-6 shadow-soft md:p-8">
          <h2 className="font-serif text-2xl font-semibold text-ink">Esto es una demostración</h2>
          <p className="mt-3 text-sm leading-6 text-muted">
            Todavía no admitimos cuentas nuevas: los negocios que ves son ficticios. Si quieres usar Hostely cuando abra en
            Vigo y Pontevedra, díselo a quien te la está enseñando y te avisamos.
          </p>
          <Link to="/login" className="mt-6 inline-flex rounded-xl bg-primary px-5 py-2.5 text-sm font-semibold text-white">
            Entrar con una cuenta de demo
          </Link>
        </div>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout variant="register">
      <div className="mx-auto w-full max-w-xl rounded-xl border border-line bg-surface p-6 shadow-soft md:p-8">
        <h2 className="mb-6 border-b border-line pb-4 font-serif text-2xl font-semibold text-ink">Crear cuenta</h2>
        <Form onSubmit={onSubmit}>
          <ErrorBanner message={error} />
          <fieldset>
            <legend className="mb-2 text-sm font-semibold text-ink">Soy un...</legend>
            <div className="grid grid-cols-2 gap-4">
              <RoleCard
                selected={role === "HOSTELER"}
                icon="storefront"
                label="Hostelero"
                onSelect={() => setRole("HOSTELER")}
              />
              <RoleCard
                selected={role === "DISTRIBUTOR"}
                icon="inventory_2"
                label="Distribuidor"
                onSelect={() => setRole("DISTRIBUTOR")}
              />
            </div>
          </fieldset>
          <Field label="Correo electrónico">
            <input
              className={inputClass}
              type="email"
              value={email}
              placeholder="ejemplo@correo.com"
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </Field>
          <Field label="Contraseña">
            <input
              className={inputClass}
              type="password"
              minLength={8}
              value={password}
              placeholder="Mínimo 8 caracteres"
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </Field>
          <label className="flex items-start gap-3 text-sm text-muted">
            <input
              className="mt-0.5 h-4 w-4 rounded border-line text-primary focus:ring-primary"
              type="checkbox"
              checked={gdpr}
              onChange={(e) => setGdpr(e.target.checked)}
              required
            />
            <span>
              Acepto los{" "}
              <Link className="font-semibold text-primary hover:underline" to="/legal/terminos">términos</Link>
              {", la "}
              <Link className="font-semibold text-primary hover:underline" to="/legal/privacidad">política de privacidad</Link>
              {" y la "}
              <Link className="font-semibold text-primary hover:underline" to="/legal/cookies">política de cookies</Link>
              , y consiento el tratamiento de mis datos para usar Hostely (RGPD). Sin esto no se puede crear la cuenta.
            </span>
          </label>
          <PrimaryButton type="submit" className="mt-2 w-full py-3">Registrarse</PrimaryButton>
        </Form>
        <p className="mt-4 text-center text-sm text-muted">
          ¿Ya tienes cuenta?{" "}
          <Link className="font-semibold text-primary hover:underline" to="/login">
            Inicia sesión
          </Link>
        </p>
      </div>
    </AuthLayout>
  );
}

function RoleCard({
  selected,
  icon,
  label,
  onSelect,
}: {
  selected: boolean;
  icon: string;
  label: string;
  onSelect: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onSelect}
      className={`relative flex cursor-pointer flex-col items-center gap-2 rounded-xl border bg-surface p-4 shadow-soft transition-colors ${
        selected ? "border-2 border-primary text-primary" : "border-line text-ink hover:bg-surface-low"
      }`}
    >
      <Icon name={icon} filled={selected} className={selected ? "text-primary" : "text-muted"} />
      <span className="text-sm font-semibold">{label}</span>
    </button>
  );
}

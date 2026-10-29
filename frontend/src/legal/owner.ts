/**
 * Legal identity of whoever runs Hostely (an autónomo or a company), injected at build time.
 * Missing values render as visible "[...]" placeholders; production builds refuse to ship them
 * (see REQUIRE_LEGAL_OWNER in vite.config.ts).
 */
const env = import.meta.env;

function value(raw: string | undefined, placeholder: string) {
  const trimmed = raw?.trim();
  return trimmed ? trimmed : `[${placeholder}]`;
}

const email = value(env.VITE_LEGAL_EMAIL, "email de contacto");

export const LEGAL_OWNER = {
  name: value(env.VITE_LEGAL_NAME, "Nombre o razón social"),
  taxId: value(env.VITE_LEGAL_NIF, "NIF"),
  address: value(env.VITE_LEGAL_ADDRESS, "domicilio"),
  email,
  privacyEmail: env.VITE_LEGAL_PRIVACY_EMAIL?.trim() || email,
  city: value(env.VITE_LEGAL_CITY, "ciudad"),
  hosting: env.VITE_LEGAL_HOSTING?.trim() || "Hetzner Online GmbH (Alemania, UE)",
  mailProvider: env.VITE_LEGAL_MAIL_PROVIDER?.trim() || "[proveedor de correo]",
  payments: env.VITE_LEGAL_PAYMENTS?.trim() || "Stripe Payments Europe, Ltd. (Irlanda, UE)",
};

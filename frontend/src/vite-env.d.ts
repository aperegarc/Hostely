/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_URL?: string;
  readonly VITE_DEMO?: string;
  readonly VITE_LEGAL_NAME?: string;
  readonly VITE_LEGAL_NIF?: string;
  readonly VITE_LEGAL_ADDRESS?: string;
  readonly VITE_LEGAL_EMAIL?: string;
  readonly VITE_LEGAL_PRIVACY_EMAIL?: string;
  readonly VITE_LEGAL_CITY?: string;
  readonly VITE_LEGAL_HOSTING?: string;
  readonly VITE_LEGAL_MAIL_PROVIDER?: string;
  readonly VITE_LEGAL_PAYMENTS?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}

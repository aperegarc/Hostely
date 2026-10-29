/// <reference types="vitest/config" />
import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";

const REQUIRED_LEGAL_VARS = [
  "VITE_LEGAL_NAME",
  "VITE_LEGAL_NIF",
  "VITE_LEGAL_ADDRESS",
  "VITE_LEGAL_EMAIL",
  "VITE_LEGAL_CITY",
  "VITE_LEGAL_MAIL_PROVIDER",
];

export default defineConfig(({ command, mode }) => {
  const env = { ...loadEnv(mode, process.cwd(), ""), ...process.env };
  if (command === "build" && env.REQUIRE_LEGAL_OWNER === "true") {
    const missing = REQUIRED_LEGAL_VARS.filter((name) => !env[name]?.trim());
    if (missing.length) {
      throw new Error(`Production build needs the legal owner data: ${missing.join(", ")}`);
    }
  }

  return {
    plugins: [react(), tailwindcss()],
    server: {
      port: 5173,
      proxy: {
        "/api": "http://localhost:8080",
      },
    },
    test: {
      environment: "jsdom",
      setupFiles: ["./src/test/setup.ts"],
      restoreMocks: true,
    },
  };
});

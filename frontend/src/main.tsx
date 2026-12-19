import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import { App } from "./App";
import { AuthProvider } from "./auth/AuthContext";
import { CookieNotice } from "./components/CookieNotice";
import { DemoBanner } from "./components/DemoBanner";
// Fuentes servidas desde nuestro dominio: ningún tercero ve la IP del visitante.
import "@fontsource/inter/400.css";
import "@fontsource/inter/500.css";
import "@fontsource/inter/600.css";
import "@fontsource-variable/source-serif-4/opsz.css";
import "./index.css";

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <DemoBanner />
        <App />
        <CookieNotice />
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
);

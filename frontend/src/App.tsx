import type { ReactNode } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth/AuthContext";
import { AppShell } from "./components/AppShell";
import { ProfileGate } from "./components/ProfileGate";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { AdminCreditsPage, AdminFunnelPage, AdminMatchesPage, AdminNeedsPage, AdminUsersPage } from "./pages/AdminPages";
import { AdminReportsPage } from "./pages/AdminReportsPage";
import { AdsPage } from "./pages/AdsPage";
import { CoveragePage } from "./pages/CoveragePage";
import { CreditsPage } from "./pages/CreditsPage";
import { DashboardPage } from "./pages/DashboardPage";
import { DistributorProfilePage } from "./pages/DistributorProfilePage";
import { HostelryMatchDetailPage } from "./pages/HostelryMatchDetailPage";
import { HostelryMatchesPage } from "./pages/HostelryMatchesPage";
import { HostelryProfilePage } from "./pages/HostelryProfilePage";
import { LegalPage } from "./pages/LegalPage";
import { LoginPage } from "./pages/LoginPage";
import { MailPage } from "./pages/MailPage";
import { NeedsPage } from "./pages/NeedsPage";
import { OpportunitiesPage } from "./pages/OpportunitiesPage";
import { OpportunityDetailPage } from "./pages/OpportunityDetailPage";
import { PresentationPage } from "./pages/PresentationPage";
import { RegisterPage } from "./pages/RegisterPage";
import { ForgotPasswordPage } from "./pages/ForgotPasswordPage";
import { ResetPasswordPage } from "./pages/ResetPasswordPage";
import { VerifyEmailPage } from "./pages/VerifyEmailPage";

function ProfilePage() {
  const { user } = useAuth();
  if (user?.role === "DISTRIBUTOR") return <DistributorProfilePage />;
  return <HostelryProfilePage />;
}

function GuestOnly({ children }: { children: ReactNode }) {
  const { user, ready } = useAuth();
  if (!ready) return null;
  if (user) return <Navigate to="/app/dashboard" replace />;
  return children;
}

export function App() {
  return (
    <Routes>
      <Route path="/" element={<PresentationPage />} />
      <Route path="/presentacion" element={<Navigate to="/" replace />} />
      <Route path="/login" element={<GuestOnly><LoginPage /></GuestOnly>} />
      <Route path="/register" element={<GuestOnly><RegisterPage /></GuestOnly>} />
      <Route path="/verify" element={<GuestOnly><VerifyEmailPage /></GuestOnly>} />
      <Route path="/forgot" element={<GuestOnly><ForgotPasswordPage /></GuestOnly>} />
      <Route path="/reset" element={<GuestOnly><ResetPasswordPage /></GuestOnly>} />
      <Route path="/legal/:slug" element={<LegalPage />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/app" element={<AppShell />}>
          <Route index element={<Navigate to="/app/dashboard" replace />} />
          <Route element={<ProfileGate />}>
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="profile" element={<ProfilePage />} />
            <Route element={<ProtectedRoute roles={["HOSTELER"]} />}>
              <Route path="needs" element={<NeedsPage />} />
              <Route path="matches" element={<HostelryMatchesPage />} />
              <Route path="matches/:id" element={<HostelryMatchDetailPage />} />
            </Route>
            <Route element={<ProtectedRoute roles={["DISTRIBUTOR"]} />}>
              <Route path="opportunities" element={<OpportunitiesPage />} />
              <Route path="opportunities/:id" element={<OpportunityDetailPage />} />
              <Route path="mail" element={<MailPage />} />
              <Route path="coverage" element={<CoveragePage />} />
              <Route path="credits" element={<CreditsPage />} />
              <Route path="ads" element={<AdsPage />} />
            </Route>
            <Route element={<ProtectedRoute roles={["ADMIN"]} />}>
              <Route path="admin/users" element={<AdminUsersPage />} />
              <Route path="admin/reports" element={<AdminReportsPage />} />
              <Route path="admin/needs" element={<AdminNeedsPage />} />
              <Route path="admin/matches" element={<AdminMatchesPage />} />
              <Route path="admin/credits" element={<AdminCreditsPage />} />
              <Route path="admin/funnel" element={<AdminFunnelPage />} />
            </Route>
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

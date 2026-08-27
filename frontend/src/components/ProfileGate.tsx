import { useEffect, useState } from "react";
import { Navigate, Outlet, useLocation } from "react-router-dom";
import { ApiError, api } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { Skeleton } from "./ui";

export function ProfileGate() {
  const { user } = useAuth();
  const location = useLocation();
  const [ready, setReady] = useState(user?.role === "ADMIN");
  const [missing, setMissing] = useState(false);

  useEffect(() => {
    if (!user || user.role === "ADMIN") {
      setReady(true);
      setMissing(false);
      return;
    }
    const path = user.role === "DISTRIBUTOR" ? "/distributors/me" : "/hostelries/me";
    let cancelled = false;
    api(path)
      .then(() => {
        if (!cancelled) {
          setMissing(false);
          setReady(true);
        }
      })
      .catch((err) => {
        if (cancelled) return;
        setMissing(err instanceof ApiError && err.status === 404);
        setReady(true);
      });
    return () => {
      cancelled = true;
    };
  }, [user, location.pathname]);

  if (!ready) {
    return (
      <div className="grid gap-4">
        <Skeleton className="h-28" />
        <Skeleton className="h-40" />
      </div>
    );
  }

  const onProfile = location.pathname.startsWith("/app/profile");
  if (missing && !onProfile) {
    return <Navigate to="/app/profile" replace />;
  }

  return <Outlet />;
}

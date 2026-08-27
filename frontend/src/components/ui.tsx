import type { FormEvent, ReactNode } from "react";
import { Link } from "react-router-dom";

export function Page({
  title,
  children,
  action,
  subtitle,
}: {
  title: string;
  children: ReactNode;
  action?: ReactNode;
  subtitle?: string;
}) {
  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="font-serif text-2xl font-semibold tracking-tight text-ink md:text-[28px] md:leading-9">
            {title}
          </h1>
          {subtitle && <p className="mt-1 text-sm text-muted">{subtitle}</p>}
        </div>
        {action}
      </div>
      {children}
    </section>
  );
}

export function Card({ children, className = "" }: { children: ReactNode; className?: string }) {
  return (
    <div className={`rounded-xl border border-line bg-surface p-4 shadow-soft md:p-6 ${className}`}>
      {children}
    </div>
  );
}

export function Field({
  label,
  children,
}: {
  label: string;
  children: ReactNode;
}) {
  return (
    <label className="block space-y-1 text-sm">
      <span className="text-sm font-semibold text-ink">{label}</span>
      {children}
    </label>
  );
}

export const inputClass =
  "w-full rounded-xl border border-line bg-surface px-3 py-2.5 text-sm text-ink outline-none placeholder:text-muted focus:border-primary focus:ring-1 focus:ring-primary";

export function CategoryChip({ children }: { children: ReactNode }) {
  return (
    <span className="rounded-full bg-primary-fixed/30 px-2 py-0.5 text-xs font-medium text-primary">
      {children}
    </span>
  );
}

export function PrimaryButton({
  children,
  disabled,
  type = "button",
  onClick,
  className = "",
}: {
  children: ReactNode;
  disabled?: boolean;
  type?: "button" | "submit";
  onClick?: () => void;
  className?: string;
}) {
  return (
    <button
      type={type}
      disabled={disabled}
      onClick={onClick}
      className={`inline-flex items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-on-primary transition-colors hover:bg-primary-container disabled:opacity-50 ${className}`}
    >
      {children}
    </button>
  );
}

export function SecondaryButton({
  children,
  disabled,
  type = "button",
  onClick,
  className = "",
}: {
  children: ReactNode;
  disabled?: boolean;
  type?: "button" | "submit";
  onClick?: () => void;
  className?: string;
}) {
  return (
    <button
      type={type}
      disabled={disabled}
      onClick={onClick}
      className={`inline-flex items-center justify-center gap-2 rounded-xl border border-line bg-surface px-4 py-2.5 text-sm font-semibold text-ink transition-colors hover:bg-surface-container disabled:opacity-50 ${className}`}
    >
      {children}
    </button>
  );
}

export function Form({
  onSubmit,
  children,
}: {
  onSubmit: (event: FormEvent) => void;
  children: ReactNode;
}) {
  return (
    <form className="grid gap-4" onSubmit={onSubmit}>
      {children}
    </form>
  );
}

export function ErrorBanner({ message }: { message?: string | null }) {
  if (!message) return null;
  return (
    <p className="rounded-md border border-danger/20 bg-danger-bg px-3 py-2 text-sm text-danger">
      {message}
    </p>
  );
}

export function Badge({
  children,
  tone = "neutral",
}: {
  children: ReactNode;
  tone?: "neutral" | "wait" | "ok" | "danger";
}) {
  const colors =
    tone === "ok"
      ? "bg-ok-bg text-ok border-ok/20"
      : tone === "wait"
        ? "bg-wait-bg text-wait border-wait/20"
        : tone === "danger"
          ? "bg-danger-bg text-danger border-danger/20"
          : "border-line bg-surface-container text-muted";
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium ${colors}`}>
      {children}
    </span>
  );
}

export function EmptyState({
  title,
  children,
  action,
}: {
  title: string;
  children: ReactNode;
  action?: ReactNode;
}) {
  return (
    <Card className="text-center">
      <p className="font-serif text-lg font-semibold text-ink">{title}</p>
      <div className="mt-2 text-sm text-muted">{children}</div>
      {action && <div className="mt-4">{action}</div>}
    </Card>
  );
}

export function Skeleton({ className = "h-24" }: { className?: string }) {
  return <div className={`animate-pulse rounded-xl bg-surface-container ${className}`} />;
}

export function SectionTitle({
  icon,
  children,
  badge,
}: {
  icon?: ReactNode;
  children: ReactNode;
  badge?: ReactNode;
}) {
  return (
    <div className="mb-4 flex items-center gap-2 border-b border-line pb-2">
      {icon}
      <h2 className="font-serif text-xl font-semibold text-ink">{children}</h2>
      {badge}
    </div>
  );
}

export function TextLink({ to, children }: { to: string; children: ReactNode }) {
  return (
    <Link to={to} className="text-sm font-semibold text-primary hover:underline">
      {children}
    </Link>
  );
}

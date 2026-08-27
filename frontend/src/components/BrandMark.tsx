import { Link } from "react-router-dom";

export function BrandMark({
  to,
  className = "h-10 w-auto max-w-[13.5rem] object-contain object-left",
}: {
  to?: string;
  className?: string;
}) {
  const image = (
    <img src="/brand/hostely-logo.png" alt="Hostely" className={className} />
  );
  if (!to) return image;
  return (
    <Link to={to} className="inline-flex shrink-0 items-center" aria-label="Hostely">
      {image}
    </Link>
  );
}

import type { DistributorPublic } from "../api/types";
import { distributorName } from "../lib/labels";
import { CatalogPreview } from "./CatalogPreview";
import { DeliveryTerms } from "./DeliveryTerms";
import { Icon } from "./Icon";
import { RatingView } from "./RatingStars";
import { Badge, Card } from "./ui";

export function DistributorShopWindow({ distributor }: { distributor: DistributorPublic }) {
  const location = [distributor.city, distributor.province].filter(Boolean).join(", ");
  return (
    <div className="grid gap-4">
      <Card>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 className="font-serif text-xl font-semibold text-ink">{distributorName(distributor)}</h2>
            {location && <p className="text-sm text-muted">{location}</p>}
            <div className="mt-1">
              <RatingView rating={distributor.rating} />
            </div>
          </div>
          {distributor.catalogAvailable && <Badge tone="ok">Catálogo disponible</Badge>}
        </div>
        {distributor.commercialDescription && (
          <p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-ink">{distributor.commercialDescription}</p>
        )}
        {!distributor.companyName && (
          <p className="mt-3 flex items-start gap-2 rounded-md bg-surface-container px-3 py-2 text-sm text-muted">
            <Icon name="visibility_off" className="!text-[18px]" />
            Verás su nombre, su catálogo y su teléfono cuando acepte tu solicitud. Así eliges por lo que ofrece, no por la marca.
          </p>
        )}
        {distributor.phone && (
          <div className="mt-4 rounded-md bg-ok-bg p-4 text-sm text-ok">
            <p className="font-semibold">Contacto</p>
            {distributor.contactName && <p>{distributor.contactName}</p>}
            <p>
              <a className="underline" href={`tel:${distributor.phone}`}>{distributor.phone}</a>
            </p>
            {distributor.email && (
              <p>
                <a className="underline" href={`mailto:${distributor.email}`}>{distributor.email}</a>
              </p>
            )}
          </div>
        )}
      </Card>
      {(distributor.deliveryDays?.length || distributor.leadTime || distributor.minOrderEuros != null) && (
        <Card>
          <p className="mb-3 text-sm font-semibold text-muted">Cómo reparte</p>
          <DeliveryTerms distributor={distributor} />
        </Card>
      )}
      <div className="grid gap-4 md:grid-cols-2">
        <Card>
          <p className="text-sm font-semibold text-muted">Categorías</p>
          <div className="mt-2 flex flex-wrap gap-2">
            {distributor.categories.map((item) => (
              <Badge key={item.id}>{item.name}</Badge>
            ))}
          </div>
        </Card>
        <Card>
          <p className="text-sm font-semibold text-muted">Atiende a</p>
          <div className="mt-2 flex flex-wrap gap-2">
            {distributor.establishmentTypes.map((item) => (
              <Badge key={item.id}>{item.name}</Badge>
            ))}
          </div>
        </Card>
      </div>
      {distributor.coverageAreaNames.length > 0 && (
        <Card>
          <p className="text-sm font-semibold text-muted">Zonas</p>
          <p className="mt-2 text-sm">{distributor.coverageAreaNames.join(" · ")}</p>
        </Card>
      )}
      {distributor.products.length > 0 && (
        <Card>
          <p className="text-sm font-semibold text-muted">Productos</p>
          <ul className="mt-2 grid gap-1 text-sm">
            {distributor.products.map((product) => (
              <li key={product.id}>
                {product.name}
                <span className="text-muted"> · {product.category.name}</span>
              </li>
            ))}
          </ul>
        </Card>
      )}
      {distributor.catalogAvailable && (
        <Card>
          <p className="mb-3 text-sm font-semibold text-muted">Catálogo</p>
          <CatalogPreview distributorId={distributor.id} filename={distributor.catalogOriginalName} />
        </Card>
      )}
    </div>
  );
}

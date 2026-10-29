import type { CatalogItem, NeedResponse, PublicOpportunity, UserResponse, WalletResponse } from "../api/types";

export const BEBIDAS: CatalogItem = { id: "cat-bebidas", code: "BEBIDAS", name: "Bebidas" };
export const CAFES: CatalogItem = { id: "cat-cafes", code: "CAFES_INFUSIONES", name: "Cafés" };
export const RESTAURANTE: CatalogItem = { id: "type-rest", code: "RESTAURANTE", name: "Restaurante" };

export function need(overrides: Partial<NeedResponse> = {}): NeedResponse {
  return { id: "need-1", category: BEBIDAS, title: "Cerveza de barril", status: "ACTIVE", ...overrides };
}

export function user(overrides: Partial<UserResponse> = {}): UserResponse {
  return { id: "u1", email: "bar@example.com", role: "HOSTELER", status: "ACTIVE", ...overrides };
}

export const WALLET: WalletResponse = { balance: 3, unlockCost: 1, adCost: 10, adDurationDays: 7 };

export function opportunity(overrides: Partial<PublicOpportunity> = {}): PublicOpportunity {
  return {
    id: "match-1",
    status: "INTERESTED",
    establishmentType: RESTAURANTE,
    city: "Pontevedra",
    province: "Pontevedra",
    needs: [need({ urgency: "NOW", monthlySpend: "OVER_3000", switchReason: "PRICE" })],
    compatibleWithZone: true,
    compatibleWithCategory: true,
    compatibleWithEstablishmentType: true,
    unlocked: false,
    hosteleroInterested: true,
    catalogAvailable: false,
    introductionSent: false,
    otherProviders: 0,
    ...overrides,
  };
}

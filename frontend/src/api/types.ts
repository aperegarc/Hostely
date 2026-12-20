export type Role = "HOSTELER" | "DISTRIBUTOR" | "ADMIN";
export type UserStatus = "PENDING" | "ACTIVE" | "SUSPENDED";
export type NeedStatus = "DRAFT" | "ACTIVE" | "CLOSED" | "EXPIRED";
export type MatchStatus = "OPEN" | "INTERESTED" | "UNLOCKED" | "CONTACTED" | "CLOSED";

export interface UserResponse {
  id: string;
  email: string;
  role: Role;
  status: UserStatus;
  /** Cuenta de demostración: solo ve negocios ficticios. */
  demo?: boolean;
}

export interface AuthResponse {
  token?: string | null;
  user: UserResponse;
  verificationRequired?: boolean;
}

export interface CatalogItem {
  id: string;
  code: string;
  name: string;
}

export interface ProductItem {
  id: string;
  name: string;
  active: boolean;
  category: CatalogItem;
}

export interface HostelryResponse {
  id: string;
  tradeName: string;
  legalName?: string | null;
  taxId?: string | null;
  establishmentType: CatalogItem;
  latitude: number;
  longitude: number;
  address?: string | null;
  city: string;
  province: string;
  contactName: string;
  phone: string;
  email: string;
  status: string;
  bio?: string | null;
  hasAvatar: boolean;
  hasCover: boolean;
  photoIds: string[];
}

export interface DistributorResponse {
  id: string;
  companyName: string;
  taxId?: string | null;
  contactName: string;
  phone: string;
  email: string;
  address?: string | null;
  city?: string | null;
  province?: string | null;
  commercialDescription?: string | null;
  acceptingOpportunities: boolean;
  catalogPdfPublic: boolean;
  catalogAvailable: boolean;
  catalogOriginalName?: string | null;
  status: string;
  categories: CatalogItem[];
  establishmentTypes: CatalogItem[];
  deliveryDays?: DayOfWeek[];
  minOrderEuros?: number | null;
  leadTime?: LeadTime | null;
}

export type DayOfWeek = "MONDAY" | "TUESDAY" | "WEDNESDAY" | "THURSDAY" | "FRIDAY" | "SATURDAY" | "SUNDAY";
export type LeadTime = "SAME_DAY" | "NEXT_DAY" | "TWO_THREE_DAYS" | "WEEKLY";

export interface DistributorPublic {
  id: string;
  /** Solo llega con la conexión aceptada. Antes, el hostelero ve `alias`. */
  companyName?: string | null;
  alias?: string | null;
  commercialDescription?: string | null;
  city?: string | null;
  province?: string | null;
  categories: CatalogItem[];
  establishmentTypes: CatalogItem[];
  coverageAreaNames: string[];
  products: ProductItem[];
  deliveryDays?: DayOfWeek[];
  minOrderEuros?: number | null;
  leadTime?: LeadTime | null;
  catalogPdfPublic: boolean;
  catalogAvailable: boolean;
  catalogOriginalName?: string | null;
  rating?: RatingSummary | null;
  contactName?: string | null;
  phone?: string | null;
  email?: string | null;
}

export type NeedUrgency = "NOW" | "THIS_MONTH" | "EXPLORING";
export type MonthlySpend = "UNDER_300" | "FROM_300_TO_1000" | "FROM_1000_TO_3000" | "OVER_3000";
export type SwitchReason = "NEW_OPENING" | "PRICE" | "SERVICE" | "MORE_OPTIONS" | "OTHER";
export type VolumeUnit = "KG" | "LITERS" | "UNITS" | "BOXES" | "KEGS";
export type DeliveryFrequency = "DAILY" | "TWICE_WEEK" | "WEEKLY" | "BIWEEKLY" | "MONTHLY";

export interface NeedResponse {
  id: string;
  category: CatalogItem;
  title?: string | null;
  description?: string | null;
  status: NeedStatus;
  expiresAt?: string | null;
  urgency?: NeedUrgency | null;
  monthlySpend?: MonthlySpend | null;
  switchReason?: SwitchReason | null;
  volumeAmount?: number | null;
  volumeUnit?: VolumeUnit | null;
  deliveryFrequency?: DeliveryFrequency | null;
  products?: string | null;
}

export interface GeoPolygon {
  type: "Polygon";
  coordinates: number[][][];
}

export interface CoverageAreaResponse {
  id: string;
  name: string;
  active: boolean;
  areaKm2: number;
  categories: CatalogItem[];
  polygon: GeoPolygon;
  warnings: string[];
}

export interface RatingSummary {
  average?: number | null;
  count: number;
}

export interface HostelryContact {
  tradeName: string;
  contactName: string;
  phone: string;
  email: string;
  address?: string | null;
  city: string;
  province: string;
}

export interface HostelryShowcase {
  bio?: string | null;
  hasAvatar: boolean;
  hasCover: boolean;
  photoIds: string[];
}

export interface PublicOpportunity {
  id: string;
  status: MatchStatus;
  establishmentType: CatalogItem;
  city: string;
  province: string;
  tradeName?: string | null;
  needs: NeedResponse[];
  compatibleWithZone: boolean;
  compatibleWithCategory: boolean;
  compatibleWithEstablishmentType: boolean;
  unlocked: boolean;
  hosteleroInterested: boolean;
  catalogAvailable: boolean;
  introductionSent: boolean;
  rating?: RatingSummary | null;
  myScore?: number | null;
  contact?: HostelryContact | null;
  mail?: MailDelivery | null;
  report?: OpportunityReport | null;
  showcase?: HostelryShowcase | null;
  /** Other distributors this hostelero is talking to right now. */
  otherProviders?: number | null;
  outcome?: "WON" | "LOST" | null;
}

export interface HostelryPromotion {
  id: string;
  headline: string;
  body?: string | null;
  hasImage: boolean;
  category?: CatalogItem | null;
  companyName: string;
  distributorId: string;
  matchId?: string | null;
  canRequestInterest: boolean;
  endsAt: string;
}

export interface PromotionItem {
  id: string;
  headline: string;
  body?: string | null;
  hasImage: boolean;
  category?: CatalogItem | null;
  status: "ACTIVE" | "PAUSED";
  startsAt: string;
  endsAt: string;
  creditsSpent: number;
  live: boolean;
}

export interface OpportunityReport {
  id: string;
  status: "OPEN" | "ACCEPTED" | "REJECTED";
  reason: "GHOST" | "CLOSED" | "UNREACHABLE" | "OTHER";
}

export interface MailDelivery {
  sentTo: string;
  localCapture: boolean;
  inboxUrl?: string | null;
}

export type CatalogSource = "PROFILE" | "UPLOAD" | "NONE";

export interface IntroductionTemplate {
  subject: string;
  body: string;
  usingDefaultSubject: boolean;
  usingDefaultBody: boolean;
  catalogAvailable: boolean;
  catalogOriginalName?: string | null;
  defaultCatalogSource: CatalogSource;
}

export interface ConnectedClient {
  matchId: string;
  tradeName: string;
  contactName: string;
  city: string;
  province: string;
  coverageAreaName?: string | null;
  status: MatchStatus;
  introductionSent: boolean;
}

export interface MailingGroup {
  id: string;
  name: string;
  memberCount: number;
  members: ConnectedClient[];
}

export interface IntroductionSendResult {
  matchId: string;
  tradeName: string;
  sentTo: string;
  ok: boolean;
  error?: string | null;
}

export interface IntroductionBatch {
  sent: number;
  failed: number;
  catalogAttached: boolean;
  catalogFilename?: string | null;
  mail: MailDelivery;
  results: IntroductionSendResult[];
}

export interface HostelryMatch {
  id: string;
  status: MatchStatus;
  interested: boolean;
  connectionAccepted: boolean;
  needs: NeedResponse[];
  distributor: DistributorPublic;
  myScore?: number | null;
}

export interface WalletResponse {
  balance: number;
  unlockCost: number;
  adCost: number;
  adDurationDays: number;
  featuredUnlocksFree?: boolean;
}

export interface CreditPackage {
  id: string;
  name: string;
  credits: number;
  priceCents?: number;
}

export interface CreditTransaction {
  id: string;
  type: string;
  amount: number;
  balanceAfter: number;
  reference?: string | null;
  matchId?: string | null;
  createdAt: string;
}

export interface ApiErrorBody {
  code: string;
  message: string;
  details?: string[];
}

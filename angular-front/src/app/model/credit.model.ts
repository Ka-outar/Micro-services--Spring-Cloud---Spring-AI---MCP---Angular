export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REFUSED';
export type DepositChannel = 'ANGULAR' | 'TELEGRAM';

export interface CreditRequest {
  reference: string;
  customerId: string;
  customerName: string;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  channel: DepositChannel;
  createdAt: string;
  decidedAt?: string;
  decisionReason?: string;
  decidedBy?: string;
}

export interface Dashboard {
  total: number;
  pending: number;
  accepted: number;
  refused: number;
  averageDecisionSeconds: number | null;
  averageDecisionHuman: string;
  byChannel: Record<string, number>;
  from?: string;
  to?: string;
}

export interface AppNotification {
  id: number;
  reference: string;
  status: string;
  message: string;
  createdAt: string;
  seen: boolean;
}

export interface LinkCode {
  code: string;
  expiresAt: string;
}

export interface LinkStatus {
  linked: boolean;
  chatId?: number;
  linkedAt?: string;
}

export const STATUS_LABELS: Record<CreditStatus, string> = {
  PENDING: 'En attente',
  ACCEPTED: 'Acceptée',
  REFUSED: 'Refusée'
};

export const STATUS_BADGES: Record<CreditStatus, string> = {
  PENDING: 'text-bg-warning',
  ACCEPTED: 'text-bg-success',
  REFUSED: 'text-bg-danger'
};

export const CHANNEL_LABELS: Record<DepositChannel, string> = {
  ANGULAR: 'Application web',
  TELEGRAM: 'Telegram'
};

/** Message lisible à partir d'une erreur HTTP (400, 403, 404, 409...). */
export function errorMessage(err: any): string {
  if (err?.status === 403) return 'Accès refusé : vous n\'avez pas le droit d\'effectuer cette action.';
  if (err?.status === 0) return 'Service injoignable. Vérifiez que les microservices sont démarrés.';
  return err?.error?.error ?? err?.error?.message ?? err?.statusText ?? 'Une erreur est survenue.';
}

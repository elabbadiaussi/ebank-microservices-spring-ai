export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export interface Credit {
  reference: string;
  clientName: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: CreditStatus;
  createdAt: string;
  decidedAt: string | null;
  decisionReason: string | null;
}

export interface CreditStats {
  pending: number;
  accepted: number;
  refused: number;
  averageDecisionSeconds: number | null;
}

export interface CreditNotification {
  eventId: string;
  reference: string;
  message: string;
  createdAt: string;
}

export const STATUS_LABELS: Record<CreditStatus, string> = {
  EN_ATTENTE: 'En attente',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
};

export const STATUS_CLASSES: Record<CreditStatus, string> = {
  EN_ATTENTE: 'text-bg-warning',
  ACCEPTEE: 'text-bg-success',
  REFUSEE: 'text-bg-danger',
};

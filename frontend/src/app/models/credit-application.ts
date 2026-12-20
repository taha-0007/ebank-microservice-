export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
export type CreditChannel = 'ANGULAR' | 'TELEGRAM';

export interface CreditApplication {
  id: number;
  reference: string;
  customerId: number;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  rejectionReason: string | null;
  channel: CreditChannel;
  createdAt: string;
  decidedAt: string | null;
  decidedBy: string | null;
}

export interface CreditDashboard {
  pending: number;
  accepted: number;
  rejected: number;
  avgDecisionHours: number;
}

export interface TelegramBindCode {
  code: string;
  expiresAt: string;
}

export interface AccountStats {
  accountId: string;
  operationCount: number;
  totalDebit: number;
  totalCredit: number;
  lastUpdated: string;
}

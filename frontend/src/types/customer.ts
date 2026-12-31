import type { CardType, EmploymentType } from './application';

export type CardStatus = 'PENDING_PIN' | 'ACTIVE' | 'LOCKED';

export interface CustomerCardSummary {
  cardId: number;
  cardholderName: string;
  maskedCardNumber: string;
  cardType: CardType;
  creditLimit: number;
  status: CardStatus;
  activatedAt?: string | null;
}

export interface CustomerProfileResponse {
  fullName: string;
  email: string;
  phone?: string | null;
  employmentType?: EmploymentType | null;
  employerName?: string | null;
  creditScore?: number | null;
  cards: CustomerCardSummary[];
}

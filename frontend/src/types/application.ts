export type ApplicationStatus = 'APPROVED' | 'DOCUMENTS_REQUIRED';
export type CardType = 'PLATINUM' | 'GOLD' | 'VISA';
export type EmploymentType =
  | 'EMPLOYED'
  | 'SELF_EMPLOYED'
  | 'UNEMPLOYED'
  | 'STUDENT'
  | 'RETIRED';
export type DocumentType =
  | 'DEMO_ID'
  | 'PASSPORT'
  | 'NATIONAL_ID'
  | 'DRIVING_LICENSE';

export interface ApplicationRequest {
  fullName: string;
  email: string;
  phone: string;
  employmentType: EmploymentType;
  employerName?: string;
  annualSalary: number;
  existingCardCount: number;
  documentType: DocumentType;
  documentNumber: string;
  submissionKey: string;
}

export interface ApplicationResponse {
  applicationId: number;
  status: ApplicationStatus;
  creditScore: number;
  cardholderName?: string | null;
  cardType?: CardType | null;
  creditLimit?: number | null;
  maskedCardNumber?: string | null;
  demoCardNumber?: string | null;
  temporaryPin?: string | null;
}

export interface ApplicationSummaryResponse {
  applicationId: number;
  status: ApplicationStatus;
  createdAt: string;
  decisionAt?: string | null;
}

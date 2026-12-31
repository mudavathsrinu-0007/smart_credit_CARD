export interface ErrorResponse {
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string> | null;
  correlationId?: string;
}

import { z } from 'zod';

export const loginSchema = z.object({
  cardNumber: z
    .string()
    .trim()
    .regex(/^[0-9\s-]{12,24}$/, 'Enter a valid synthetic card number'),
  temporaryPin: z
    .string()
    .trim()
    .regex(/^\d{4}$/, 'Temporary PIN must be 4 numeric digits'),
  documentNumber: z
    .string()
    .trim()
    .min(3, 'Document number must be 3 to 50 characters')
    .max(50, 'Document number must be 3 to 50 characters'),
});

export type LoginFormValues = z.infer<typeof loginSchema>;

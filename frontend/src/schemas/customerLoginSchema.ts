import { z } from 'zod';

export const accountLoginSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, 'Email is required')
    .email('Please enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

export type AccountLoginFormValues = z.infer<typeof accountLoginSchema>;

export const customerLoginSchema = z.object({
  cardNumber: z
    .string()
    .trim()
    .regex(/^[0-9\s-]{12,24}$/, 'Enter a valid synthetic card number'),
  pin: z
    .string()
    .trim()
    .regex(/^\d{4}$/, 'PIN must be 4 numeric digits'),
});

export type CustomerLoginFormValues = z.infer<typeof customerLoginSchema>;

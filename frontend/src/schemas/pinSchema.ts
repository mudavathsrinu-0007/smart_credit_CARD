import { z } from 'zod';

export const pinSchema = z
  .object({
    newPin: z
      .string()
      .regex(/^\d{4}$/, 'New PIN must be exactly 4 numeric digits'),
    confirmPin: z
      .string()
      .regex(/^\d{4}$/, 'Confirm PIN must be exactly 4 numeric digits'),
  })
  .refine((data) => data.newPin === data.confirmPin, {
    message: 'New PIN and confirmation PIN must match',
    path: ['confirmPin'],
  });

export type PinFormValues = z.infer<typeof pinSchema>;

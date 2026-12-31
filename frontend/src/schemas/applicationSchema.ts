import { z } from 'zod';

const employmentTypes = [
  'EMPLOYED',
  'SELF_EMPLOYED',
  'UNEMPLOYED',
  'STUDENT',
  'RETIRED',
] as const;

const documentTypes = [
  'DEMO_ID',
  'PASSPORT',
  'NATIONAL_ID',
  'DRIVING_LICENSE',
] as const;

export const applicationSchema = z
  .object({
    fullName: z
      .string()
      .trim()
      .min(1, 'Full name is required')
      .max(120, 'Full name must not exceed 120 characters'),
    email: z
      .string()
      .trim()
      .min(1, 'Email is required')
      .email('Please enter a valid email address')
      .max(150, 'Email must not exceed 150 characters'),
    phone: z
      .string()
      .trim()
      .regex(
        /^[0-9+\-()\s]{7,20}$/,
        'Phone number must be 7 to 20 valid characters',
      ),
    employmentType: z.enum(employmentTypes, {
      message: 'Employment type is required',
    }),
    employerName: z
      .string()
      .trim()
      .max(120, 'Employer name must not exceed 120 characters')
      .optional()
      .or(z.literal('')),
    annualSalary: z.preprocess(
      (val) => {
        if (val === '' || val === null || val === undefined) return NaN;
        return Number(val);
      },
      z
        .number({ message: 'Annual salary must be a valid number' })
        .min(0, 'Annual salary must be non-negative')
        .refine((n) => Number.isFinite(n), 'Annual salary is required'),
    ),
    existingCardCount: z.preprocess(
      (val) => {
        if (val === '' || val === null || val === undefined) return NaN;
        return Number(val);
      },
      z
        .number({ message: 'Existing card count must be a whole number' })
        .int('Existing card count must be a whole number')
        .min(0, 'Existing card count must be non-negative')
        .max(100, 'Existing card count must not exceed 100'),
    ),
    documentType: z.enum(documentTypes, {
      message: 'Document type is required',
    }),
    documentNumber: z
      .string()
      .trim()
      .min(3, 'Document number must be 3 to 50 characters')
      .max(50, 'Document number must be 3 to 50 characters'),
  })
  .superRefine((data, ctx) => {
    const requiresEmployer =
      data.employmentType === 'EMPLOYED' ||
      data.employmentType === 'SELF_EMPLOYED';
    if (requiresEmployer && (!data.employerName || data.employerName.trim().length === 0)) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ['employerName'],
        message: 'Employer name is required for the selected employment type',
      });
    }
  });

export type ApplicationFormValues = z.infer<typeof applicationSchema>;

import { applicationSchema } from '../../src/schemas/applicationSchema';

describe('applicationSchema', () => {
  const validPayload = {
    fullName: 'Alex Mercer',
    email: 'alex@example.test',
    phone: '5551234567',
    employmentType: 'EMPLOYED' as const,
    employerName: 'Acme Corp',
    annualSalary: 120000,
    existingCardCount: 1,
    documentType: 'DEMO_ID' as const,
    documentNumber: 'DEMO-1001',
  };

  it('accepts valid application with zero existing cards', () => {
    const res = applicationSchema.safeParse({
      ...validPayload,
      existingCardCount: 0,
    });
    expect(res.success).toBe(true);
  });

  it('rejects negative annualSalary and fractional existingCardCount', () => {
    const res = applicationSchema.safeParse({
      ...validPayload,
      annualSalary: -1,
      existingCardCount: 1.5,
    });
    expect(res.success).toBe(false);
  });

  it('requires employerName when EMPLOYED', () => {
    const res = applicationSchema.safeParse({
      ...validPayload,
      employerName: '',
    });
    expect(res.success).toBe(false);
  });

  it('allows blank employerName when STUDENT', () => {
    const res = applicationSchema.safeParse({
      ...validPayload,
      employmentType: 'STUDENT',
      employerName: '',
    });
    expect(res.success).toBe(true);
  });
});

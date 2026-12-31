import { pinSchema } from '../../src/schemas/pinSchema';

describe('pinSchema', () => {
  it('accepts matching 4-digit PINs', () => {
    const res = pinSchema.safeParse({ newPin: '4321', confirmPin: '4321' });
    expect(res.success).toBe(true);
  });

  it('rejects non-numeric or wrong length PINs', () => {
    expect(
      pinSchema.safeParse({ newPin: '12a4', confirmPin: '12a4' }).success,
    ).toBe(false);
    expect(
      pinSchema.safeParse({ newPin: '123', confirmPin: '123' }).success,
    ).toBe(false);
  });

  it('rejects mismatched confirmation PIN', () => {
    const res = pinSchema.safeParse({ newPin: '4321', confirmPin: '8765' });
    expect(res.success).toBe(false);
  });
});

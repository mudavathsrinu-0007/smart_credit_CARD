import {
  formatCardNumberDisplay,
  formatUsd,
  maskCardLastFour,
} from '../../src/utils/formatters';

describe('formatters', () => {
  it('formats USD currency cleanly', () => {
    expect(formatUsd(40000)).toBe('$40,000');
    expect(formatUsd(10000)).toBe('$10,000');
  });

  it('formats card numbers in 4-digit groups', () => {
    expect(formatCardNumberDisplay('4999123456789012')).toBe(
      '4999 1234 5678 9012',
    );
  });

  it('masks card number keeping last four digits', () => {
    expect(maskCardLastFour('9012')).toBe('•••• •••• •••• 9012');
  });
});

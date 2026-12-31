import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../../src/context/AuthContext';
import { CustomerProfilePage } from '../../src/pages/CustomerProfilePage';
import { customerService } from '../../src/services/customerService';

jest.mock('../../src/services/customerService', () => ({
  customerService: {
    getMyProfile: jest.fn(),
    getMyCards: jest.fn(),
  },
}));

describe('CustomerProfilePage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('renders customer profile and masked card details', async () => {
    (customerService.getMyProfile as jest.Mock).mockResolvedValue({
      fullName: 'Alex Mercer',
      email: 'alex@example.test',
      phone: '5551234567',
      employmentType: 'EMPLOYED',
      employerName: 'Acme Corp',
      creditScore: 500,
      cards: [
        {
          cardId: 1,
          cardholderName: 'Alex Mercer',
          maskedCardNumber: '•••• •••• •••• 1234',
          cardType: 'PLATINUM',
          creditLimit: 40000,
          status: 'ACTIVE',
          activatedAt: '2026-12-31T05:00:00Z',
        },
      ],
    });

    render(
      <MemoryRouter>
        <AuthProvider>
          <CustomerProfilePage />
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { name: 'Alex Mercer' }),
    ).toBeInTheDocument();
    expect(screen.getAllByText('Alex Mercer')).toHaveLength(2);
    expect(screen.getByText('500')).toBeInTheDocument();
    expect(screen.getByText('•••• •••• •••• 1234')).toBeInTheDocument();
    expect(screen.getByText('PLATINUM')).toBeInTheDocument();
    expect(screen.getByText('$40,000')).toBeInTheDocument();
    expect(screen.getByText('ACTIVE')).toBeInTheDocument();
  });
});

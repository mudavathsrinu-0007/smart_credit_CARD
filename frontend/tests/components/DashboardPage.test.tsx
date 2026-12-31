import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../../src/context/AuthContext';
import { DashboardPage } from '../../src/pages/DashboardPage';
import { customerService } from '../../src/services/customerService';

jest.mock('../../src/services/customerService', () => ({
  customerService: {
    getMyProfile: jest.fn(),
    getMyCards: jest.fn(),
  },
}));

describe('DashboardPage', () => {
  it('renders overview, multiple cards, and profile details', async () => {
    (customerService.getMyProfile as jest.Mock).mockResolvedValue({
      fullName: 'Elena Rostova',
      email: 'elena@example.test',
      phone: '5552223344',
      employmentType: 'EMPLOYED',
      employerName: 'Apex Labs',
      creditScore: 500,
      cards: [
        {
          cardId: 1,
          cardholderName: 'Elena Rostova',
          maskedCardNumber: '•••• •••• •••• 1111',
          cardType: 'PLATINUM',
          creditLimit: 40000,
          status: 'ACTIVE',
        },
        {
          cardId: 2,
          cardholderName: 'Elena Rostova',
          maskedCardNumber: '•••• •••• •••• 2222',
          cardType: 'GOLD',
          creditLimit: 20000,
          status: 'PENDING_PIN',
        },
      ],
    });

    render(
      <MemoryRouter>
        <AuthProvider>
          <DashboardPage />
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { name: 'Elena Rostova' }),
    ).toBeInTheDocument();
    expect(screen.getByText('•••• •••• •••• 1111')).toBeInTheDocument();
    expect(screen.getByText('•••• •••• •••• 2222')).toBeInTheDocument();
    expect(screen.getByText('Pending PIN Setup')).toBeInTheDocument();
  });
});

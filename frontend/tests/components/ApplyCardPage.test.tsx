import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../../src/context/AuthContext';
import { ApplyCardPage } from '../../src/pages/ApplyCardPage';
import { applicationService } from '../../src/services/applicationService';

jest.mock('../../src/services/applicationService', () => ({
  applicationService: {
    submitApplication: jest.fn(),
  },
}));

describe('ApplyCardPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('shows validation errors for missing mandatory fields', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AuthProvider>
          <ApplyCardPage />
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.click(screen.getByRole('button', { name: /submit application/i }));

    expect(await screen.findByText(/full name is required/i)).toBeInTheDocument();
    expect(applicationService.submitApplication).not.toHaveBeenCalled();
  });

  it('submits valid payload and navigates to application result', async () => {
    const user = userEvent.setup();
    (applicationService.submitApplication as jest.Mock).mockResolvedValue({
      applicationId: 101,
      status: 'APPROVED',
      creditScore: 500,
      cardType: 'PLATINUM',
      creditLimit: 40000,
      maskedCardNumber: '•••• •••• •••• 1234',
      demoCardNumber: '4999000000001234',
      temporaryPin: '4321',
    });

    render(
      <MemoryRouter initialEntries={['/apply']}>
        <AuthProvider>
          <Routes>
            <Route path="/apply" element={<ApplyCardPage />} />
            <Route
              path="/application-result"
              element={<div>Result Page Reached</div>}
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.type(screen.getByLabelText(/full name/i), 'Alex Mercer');
    await user.type(screen.getByLabelText(/email address/i), 'alex@example.test');
    await user.type(screen.getByLabelText(/phone number/i), '5551234567');
    await user.type(screen.getByLabelText(/employer name/i), 'Acme Corp');
    await user.type(screen.getByLabelText(/annual salary/i), '250000');
    await user.type(screen.getByLabelText(/document number/i), 'DEMO-1001');

    await user.click(screen.getByRole('button', { name: /submit application/i }));

    await waitFor(() => {
      expect(applicationService.submitApplication).toHaveBeenCalledTimes(1);
    });
    expect(await screen.findByText(/result page reached/i)).toBeInTheDocument();
  });
});

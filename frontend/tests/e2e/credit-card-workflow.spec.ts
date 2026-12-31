import { expect, test } from '@playwright/test';

test.describe('SmartCredit End-to-End Customer Journey', () => {
  test('redirects unauthenticated access from /change-pin and /profile', async ({
    page,
  }) => {
    await page.goto('/change-pin');
    await expect(page).toHaveURL(/\/first-time-login$/);
    await expect(
      page.getByRole('heading', { name: /first-time login/i }),
    ).toBeVisible();

    await page.goto('/profile');
    await expect(page).toHaveURL(/\/login$/);
    await expect(
      page.getByRole('heading', { name: /customer login/i }),
    ).toBeVisible();
  });

  test('completes approved application, first-time login, PIN change, and rejects old temporary PIN', async ({
    page,
  }) => {
    const uniqueSuffix = `${Date.now()}-${Math.floor(Math.random() * 10000)}`;
    const documentNumber = `DEMO-E2E-${uniqueSuffix}`;

    await page.goto('/');
    await page.getByRole('link', { name: /apply now/i }).first().click();
    await expect(page).toHaveURL(/\/apply$/);

    await page.getByLabel(/full name/i).fill('Jordan Vance');
    await page
      .getByLabel(/email address/i)
      .fill(`jordan.${uniqueSuffix}@example.test`);
    await page.getByLabel(/phone number/i).fill('5551112233');
    await page.getByLabel(/employment type/i).selectOption('EMPLOYED');
    await page.getByLabel(/employer name/i).fill('Northstar Bank Demo');
    await page.getByLabel(/annual salary/i).fill('250000');
    await page.getByLabel(/existing credit card count/i).fill('0');
    await page.getByLabel(/document type/i).selectOption('DEMO_ID');
    await page.getByLabel(/document number/i).fill(documentNumber);

    await page.getByRole('button', { name: /submit application/i }).click();

    await expect(page).toHaveURL(/\/application-result$/);
    await expect(page.getByText('Approved', { exact: true })).toBeVisible();
    await expect(page.getByText('500')).toBeVisible();
    await expect(page.getByText('PLATINUM')).toBeVisible();
    await expect(page.getByText('$40,000')).toBeVisible();

    const demoCardNumber = (
      await page.locator('dt:has-text("Demo Card Number") + dd').innerText()
    ).trim();
    const temporaryPin = (
      await page
        .locator('dt:has-text("Temporary 4-Digit PIN") + dd')
        .innerText()
    ).trim();

    await page
      .getByRole('button', { name: /continue to first-time login/i })
      .click();
    await expect(page).toHaveURL(/\/first-time-login$/);

    await page.getByLabel(/synthetic card number/i).fill(demoCardNumber);
    await page.getByLabel(/temporary 4-digit pin/i).fill(temporaryPin);
    await page.getByLabel(/original document id/i).fill(documentNumber);
    await page.getByRole('button', { name: /verify & continue/i }).click();

    await expect(page).toHaveURL(/\/change-pin$/);

    const newPin = temporaryPin === '4321' ? '8765' : '4321';
    await page.getByLabel(/^new 4-digit pin/i).fill(newPin);
    await page.getByLabel(/confirm new pin/i).fill(newPin);
    await page
      .getByRole('button', { name: /activate card & save pin/i })
      .click();

    await expect(page).toHaveURL(/\/success$/);
    await expect(
      page.getByRole('heading', { name: /card activated & pin updated/i }),
    ).toBeVisible();

    // Verify old temporary PIN cannot be reused for first-time login
    await page.goto('/first-time-login');
    await page.getByLabel(/synthetic card number/i).fill(demoCardNumber);
    await page.getByLabel(/temporary 4-digit pin/i).fill(temporaryPin);
    await page.getByLabel(/original document id/i).fill(documentNumber);
    await page.getByRole('button', { name: /verify & continue/i }).click();

    await expect(page.getByRole('alert')).toBeVisible();
    await expect(page).toHaveURL(/\/first-time-login$/);

    // Regular customer login with activated card and new PIN -> Dashboard -> Logout
    await page.goto('/login');
    await page.getByRole('button', { name: /card & pin/i }).click();
    await page.getByLabel(/^card number/i).fill(demoCardNumber);
    await page.getByLabel(/^4-digit pin/i).fill(newPin);
    await page.getByRole('button', { name: /sign in with card/i }).click();

    await expect(page).toHaveURL(/\/dashboard$/);
    await expect(
      page.getByRole('heading', { name: 'Jordan Vance' }),
    ).toBeVisible();
    await expect(page.getByText('500')).toBeVisible();
    await expect(page.getByText('PLATINUM')).toBeVisible();
    await expect(page.getByText('ACTIVE', { exact: true })).toBeVisible();

    await page.getByRole('button', { name: /^logout$/i }).first().click();
    await expect(page).toHaveURL(/\/$/);

    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('registers new customer account, logs in, applies from dashboard, and logs out to landing page', async ({
    page,
  }) => {
    const uniqueSuffix = `${Date.now()}-${Math.floor(Math.random() * 10000)}`;
    const email = `elena.${uniqueSuffix}@example.test`;

    await page.goto('/');
    await page.getByRole('link', { name: /^register$/i }).first().click();
    await expect(page).toHaveURL(/\/register$/);

    await page.getByLabel(/full name/i).fill('Elena Rostova');
    await page.getByLabel(/email address/i).fill(email);
    await page.getByLabel(/^password/i).fill('Password123!');
    await page.getByLabel(/confirm password/i).fill('Password123!');
    await page.getByRole('button', { name: /^register$/i }).click();

    // Registration redirects to /login
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByText(/registration successful/i)).toBeVisible();

    await page.getByLabel(/email address/i).fill(email);
    await page.getByLabel(/^password/i).fill('Password123!');
    await page.getByRole('button', { name: /^sign in$/i }).click();

    await expect(page).toHaveURL(/\/dashboard$/);
    await expect(
      page.getByRole('heading', { name: 'Elena Rostova' }),
    ).toBeVisible();

    await page.getByRole('link', { name: /\+ apply for card/i }).click();
    await expect(page).toHaveURL(/\/apply$/);

    await page.getByLabel(/full name/i).fill('Elena Rostova');
    await page.getByLabel(/email address/i).fill(email);
    await page.getByLabel(/phone number/i).fill('5552223344');
    await page.getByLabel(/employment type/i).selectOption('EMPLOYED');
    await page.getByLabel(/employer name/i).fill('Apex Labs');
    await page.getByLabel(/annual salary/i).fill('180000');
    await page.getByLabel(/existing credit card count/i).fill('0');
    await page.getByLabel(/document type/i).selectOption('DEMO_ID');
    await page
      .getByLabel(/document number/i)
      .fill(`DEMO-REG-${uniqueSuffix}`);
    await page.getByRole('button', { name: /submit application/i }).click();

    await expect(page).toHaveURL(/\/application-result$/);
    await expect(page.getByText('VISA')).toBeVisible();

    await page.getByRole('link', { name: /^dashboard$/i }).click();
    await expect(page).toHaveURL(/\/dashboard$/);
    await expect(page.getByText('VISA')).toBeVisible();
    await expect(page.getByText('Pending PIN Setup')).toBeVisible();
    await expect(page.getByText('Approved', { exact: true })).toBeVisible();

    await page.getByRole('button', { name: /^logout$/i }).first().click();
    await expect(page).toHaveURL(/\/$/);
  });

  test('processes documents-required application without issuing a card', async ({
    page,
  }) => {
    const uniqueSuffix = `${Date.now()}-${Math.floor(Math.random() * 10000)}`;

    await page.goto('/apply');
    await page.getByLabel(/full name/i).fill('Taylor Reed');
    await page
      .getByLabel(/email address/i)
      .fill(`taylor.${uniqueSuffix}@example.test`);
    await page.getByLabel(/phone number/i).fill('5554443322');
    await page.getByLabel(/employment type/i).selectOption('STUDENT');
    await page.getByLabel(/annual salary/i).fill('35000');
    await page.getByLabel(/existing credit card count/i).fill('0');
    await page.getByLabel(/document type/i).selectOption('DEMO_ID');
    await page
      .getByLabel(/document number/i)
      .fill(`DEMO-DOC-${uniqueSuffix}`);

    await page.getByRole('button', { name: /submit application/i }).click();

    await expect(page).toHaveURL(/\/application-result$/);
    await expect(
      page.getByText('Documents Required', { exact: true }),
    ).toBeVisible();
    await expect(page.getByText('50', { exact: true })).toBeVisible();
    await expect(
      page.getByText(/no card number or pin has been generated/i),
    ).toBeVisible();
  });
});

# SmartCredit — Frontend Implementation Guide

Read the [root README](../README.md) and [backend README](../backend/README.md) before implementation. This is the required React customer portal for the credit card application system. Use the backend REST contract as the source of truth.

## 1. Stack and usage

| Technology | Use |
|---|---|
| React + TypeScript | Reusable typed UI and pages |
| Vite | Dev server and production build |
| Tailwind CSS | Consistent responsive banking UI |
| React Router | Routes and navigation guards |
| React Hook Form + Zod | Input handling and client-side validation |
| Axios | Central API client and error handling |
| Context API | Short-lived PIN_SETUP authentication state |
| Jest | Utility and schema testing |
| React Testing Library | User-facing component tests |
| Playwright | Browser end-to-end tests |

Use aligned, compatible versions and the existing lockfile. Use Context API for authentication, not both Redux and Context. No fake backend decisions in production pages.

## 2. Folder/file structure

```text
frontend/
├── README.md
├── package.json
├── package-lock.json
├── vite.config.ts
├── tsconfig.json
├── index.html
├── .env.example
├── jest.config.cjs
├── playwright.config.ts
├── src/
│   ├── api/
│   │   └── axiosInstance.ts
│   ├── assets/
│   │   └── images/
│   ├── components/
│   │   ├── common/
│   │   │   ├── Button.tsx
│   │   │   ├── Input.tsx
│   │   │   ├── LoadingSpinner.tsx
│   │   │   ├── CreditCard.tsx
│   │   │   └── StatusBadge.tsx
│   │   └── layout/
│   │       ├── Navbar.tsx
│   │       ├── Footer.tsx
│   │       └── MainLayout.tsx
│   ├── config/
│   │   └── apiConfig.ts
│   ├── context/
│   │   └── AuthContext.tsx
│   ├── hooks/
│   │   └── useAuth.ts
│   ├── pages/
│   │   ├── HomePage.tsx
│   │   ├── ApplyCardPage.tsx
│   │   ├── ApplicationResultPage.tsx
│   │   ├── FirstTimeLoginPage.tsx
│   │   ├── ChangePinPage.tsx
│   │   ├── SuccessPage.tsx
│   │   └── NotFoundPage.tsx
│   ├── routes/
│   │   ├── AppRoutes.tsx
│   │   └── ProtectedRoute.tsx
│   ├── schemas/
│   │   ├── applicationSchema.ts
│   │   ├── loginSchema.ts
│   │   └── pinSchema.ts
│   ├── services/
│   │   ├── applicationService.ts
│   │   ├── authService.ts
│   │   └── cardService.ts
│   ├── types/
│   │   ├── application.ts
│   │   ├── customer.ts
│   │   ├── card.ts
│   │   ├── auth.ts
│   │   └── api.ts
│   ├── utils/
│   │   └── formatters.ts
│   ├── App.tsx
│   ├── main.tsx
│   └── index.css
└── tests/
    ├── setup.ts
    ├── unit/
    │   ├── applicationSchema.test.ts
    │   ├── pinSchema.test.ts
    │   └── formatters.test.ts
    ├── components/
    │   ├── ApplyCardPage.test.tsx
    │   ├── ApplicationResultPage.test.tsx
    │   ├── FirstTimeLoginPage.test.tsx
    │   ├── ChangePinPage.test.tsx
    │   └── ProtectedRoute.test.tsx
    └── e2e/
        └── credit-card-workflow.spec.ts
```

Create only necessary files, not empty placeholders. Add DashboardPage.tsx only if separate normal customer authentication is approved and implemented. Test config extension can match the existing toolchain; avoid redundant JS/TS equivalents.

## 3. Naming and clean code

- Components/pages/context: PascalCase.tsx. Hooks: useSomething.ts. Services/schemas/utils/types/config: camelCase.ts. Keep folders lowercase.
- Components render UI; services perform HTTP requests; schemas validate; types describe DTOs; hooks contain reusable stateful behavior; Context stores auth state.
- No direct Axios calls repeated inside pages. No hardcoded API URLs outside config.
- Reusable form fields, buttons, loading and status components; no unnecessary abstractions. Use typed props and responses; avoid any.
- Short meaningful comments above important blocks (submission protection, error mapping, token expiry, route guards, PIN confirmation). Do not comment obvious lines or place secrets in source.
- Use clear UI labels rather than raw developer enums, and preserve backend status as typed values.

## 4. Design and routes

Design an original, professional bank portal: navy/white palette, clear hierarchy, subtle gold accent, consistent form spacing, responsive layout, keyboard accessibility, accessible labels and visible focus. Display loading/error/success states. Use synthetic card artwork/branding.

| Route | Page | Access |
|---|---|---|
| / | HomePage | Public |
| /apply | ApplyCardPage | Public |
| /application-result | ApplicationResultPage | In-memory result from current submission only; redirect to apply/home if absent |
| /first-time-login | FirstTimeLoginPage | Public |
| /register | RegisterPage | Public (new customer account) |
| /login | LoginPage | Public (email/password or activated card/PIN) |
| /dashboard | DashboardPage | Protected: `ACCOUNT_AUTH` or `CUSTOMER_AUTH` |
| /change-pin | ChangePinPage | Protected: valid PIN_SETUP session |
| /profile | CustomerProfilePage | Protected: valid CUSTOMER_AUTH session |
| /success | SuccessPage | Confirmation from successful change; no credentials |
| * | NotFoundPage | Public |

Optional authenticated /dashboard only after distinct normal auth is added. Do not add admin/signup workflows by default. No card number, document ID or PIN in browser URL, route state persisted in history, query params or local/session storage.

### Page requirements

**HomePage**: brand, clear description, Apply Now and First-Time Login CTAs. Illustrative card styles; no misleading claim of real bank services.

**ApplyCardPage**: personal, employment, financial, identity sections. Required fullName/email/phone/employmentType, employerName when applicable, annualSalary USD, existingCardCount, documentType/documentNumber. Use React Hook Form + Zod; explicit decimal and integer handling (blank is invalid, zero is valid where allowed), trim and validate. Prevent duplicate submits while pending. Generate a stable submissionKey per attempted application (reuse key for a network retry; new key only for a new intent). Never expose identity details through URL/logs. Submit to backend; show field-level and general errors; do not score locally.

**ApplicationResultPage**: Display server-returned score and status. Approved: bank card visual, type, formatted credit limit in USD, masked card and clearly marked one-time synthetic card number + temporary PIN for demo. Acknowledge/continue to first-time login; clear issuance credentials on leaving or after a brief timeout; refresh intentionally loses them. Documents required: helpful message and no card/PIN, no processing subsequent docs. Never cache sensitive response or pass it into browser history.

**FirstTimeLoginPage**: cardNumber, temporaryPin (masked input), documentNumber; submit via authService, generic invalid verification message; handle expiry/throttling. On success, store scoped setup token in memory and navigate to /change-pin. Don't use email/password UI from reusable starter unchanged.

**ChangePinPage**: newPin, confirmPin masked, numeric input mode, fixed four-digit demo rule, match confirmation. Submit once with scoped bearer token. On success clear temporary authentication and form values, route to /success. On expiry/401 redirect to first-time login; for invalid input retain only safe form state as appropriate; do not echo secrets in errors.

**SuccessPage**: clear successful activation/PIN change message and Home action. Zero PIN/card credential display.

## 5. API integration and types

Set `VITE_API_BASE_URL` in local .env (public config only, never secrets):

```dotenv
VITE_API_BASE_URL=http://localhost:8080/api
```

Create .env.example with the same non-secret default. Configure Axios baseURL in apiConfig/axiosInstance, timeout, sanitized error mapping and bearer header only when required. Do not enable credential cookies for this in-memory bearer implementation; if auth strategy changes, align CORS/CSRF and both READMEs before coding.

| Service/method | HTTP endpoint | Request → result |
|---|---|---|
| applicationService.submitApplication | POST /applications | ApplicationRequest → ApplicationResponse |
| authService.firstTimeLogin | POST /auth/first-time-login | FirstTimeLoginRequest → AuthResponse |
| cardService.changePin | POST /cards/change-pin | ChangePinRequest + setup bearer token → 204 |
| authService.logout | POST /auth/logout | setup bearer token → 204 |

Base URL includes /api, so avoid double /api paths. Optional endpoints for card/score/status only after backend implements authorized ownership access. Never call internal rating or approval services separately from frontend.

Example TypeScript contracts (match backend actual DTOs exactly):

```ts
export type ApplicationStatus = "APPROVED" | "DOCUMENTS_REQUIRED";
export type CardType = "PLATINUM" | "GOLD" | "VISA";

export interface ApplicationRequest {
  fullName: string;
  email: string;
  phone: string;
  employmentType: string;
  employerName?: string;
  annualSalary: number;
  existingCardCount: number;
  documentType: string;
  documentNumber: string;
  submissionKey: string;
}
export interface ApplicationResponse {
  applicationId: number;
  status: ApplicationStatus;
  creditScore: number;
  cardholderName?: string | null;
  cardType?: CardType | null;
  creditLimit?: number | null;
  maskedCardNumber?: string | null;
  demoCardNumber?: string | null;
  temporaryPin?: string | null;
}
export interface FirstTimeLoginRequest {
  cardNumber: string;
  temporaryPin: string;
  documentNumber: string;
}
export interface AuthResponse {
  accessToken: string;
  expiresIn: number;
  scope: "PIN_SETUP";
}
export interface ChangePinRequest {
  newPin: string;
  confirmPin: string;
}
export interface ErrorResponse {
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
  correlationId?: string;
}
```

Confirm enum values against backend (DEMO_ID is proposed synthetic document type). Never assume a score or credit limit if absent. Display USD using Intl.NumberFormat. Use strings for PIN/card/document to preserve leading zeroes; never convert credentials to numbers.

## 6. AuthContext and protected route

AuthContext owns { accessToken, expiresAt, scope, verification state }, with login/clear/logout methods. Tokens exist only in memory. No localStorage, sessionStorage, cookies, browser history or logging. Inactivity/tab switching alone must not reset a still-valid setup token; expiry or refresh does, by design. Return to first-time login when session absent or expired. Setup token is intentionally not a standard persistent account login.

- FirstTimeLoginPage calls authService via context and stores valid signed server result.
- ProtectedRoute checks scope and expiry for UX; backend remains authoritative.
- Axios attaches authorization to PIN setup/logout only, not public endpoints.
- On 401/403 clear invalid setup state as appropriate; handle errors safely. Logout calls backend invalidation and clears local state even if network error (show safe warning if needed).
- On success clear session since backend invalidated it. Clear sensitive inputs/results on navigation, completion or expiry. Never automatically retry PIN mutation.

## 7. Error handling and security

| Response | UI behavior |
|---|---|
| 400 | Map fieldErrors to form; safe general validation message |
| 401 | Generic verification failed / session expired; redirect for protected flow |
| 403 | No access to protected action; clear invalid scope/session |
| 409 | Duplicate/conflict message; no repeated issuance |
| 429 | Attempt limit reached; ask user to retry later, obey server policy |
| 500/network | Safe retry guidance; no stack traces or raw response dumps |

- Client validation improves usability; server validation is mandatory.
- React text rendering by default; do not use dangerouslySetInnerHTML or embed raw responses.
- Never expose credentials in devtools logging, analytics, error reports, URLs, hidden form state saved to storage, or screenshots for shared demos.
- For the hackathon only, one-time synthetic credentials are shown in memory on approved result. Never use real card or identity data.
- Disable submissions while pending, handle slow responses, reset sensitive fields after completion. Use readable error text and accessible input descriptions.

## 8. Testing during frontend implementation

| Tool | Scope | Test cases |
|---|---|---|
| Jest | Unit | non-negative salary/count, integer card count, valid/invalid PIN, mismatch confirmation, USD formatter |
| React Testing Library | Component | errors for mandatory fields, disabled submission, API invoked with valid payload, approval/documents-required view, auth form errors, token-protected routing and success |
| Playwright | End-to-end | synthetic approved journey through PIN change, denied old credential/token, documents-required journey, invalid application and verification |

Use `tests/unit` for pure schema/helper tests, `tests/components` for page/component tests, `tests/e2e` for browser tests. Mock network via targeted service mocks or appropriate API mocking; avoid depending on real backend for unit/component tests. Run Playwright against a separate local backend and isolated test DB/fixtures when possible; use unique submission keys, avoid destructive resets of development data.

Configure Jest TypeScript/JSX transform, jsdom, setup import of @testing-library/jest-dom, and a compatible strategy for Vite import.meta.env in tests (mock/configure apiConfig). Keep Jest and Playwright test matching separate. Playwright traces/screenshots/videos may capture demo credentials; disable capture for sensitive flows or redact/keep artifacts private. Do not print credentials in test output.

Implement tests at the same time as each page, not after all pages. Example: implement ApplyCardPage + application schema + tests in one task; next login page + tests; then change PIN + tests. Write test cases for error and loading states, not just happy path.

## 9. Setup and terminal commands

From project root, only scaffold when no frontend project exists. Inspect first. Example for a new project:

```powershell
npm create vite@latest frontend -- --template react-ts
cd frontend
npm install
npm install react-router-dom axios react-hook-form zod @hookform/resolvers
npm install -D tailwindcss @tailwindcss/vite
npm install -D jest jest-environment-jsdom @types/jest @testing-library/react @testing-library/jest-dom @testing-library/user-event @playwright/test
npx playwright install
```

Tailwind commands above assume the Vite plugin approach; if an existing Tailwind version uses another setup, preserve it. Configure CSS integration, Jest transforms and Playwright using mutually compatible dependencies. Do not reinstall or upgrade existing working packages without agreement. Add explicit scripts to package.json for `test` (Jest), `typecheck` (tsc --noEmit or appropriate project checker), `lint`, `build`, and optionally `test:e2e` (playwright test). Ensure commands match the actual generated config.

Run from frontend directory with backend and MySQL running separately:

```powershell
npm install
npm run dev
```

Use npm ci instead of npm install if a valid committed lockfile is already present and no dependency changes are needed. Verify actual dev URL, default http://localhost:5173. Ensure frontend origin matches backend CORS config.

```powershell
npm test -- --runInBand
npm test -- --runInBand tests/unit/applicationSchema.test.ts
npm run typecheck
npm run lint
npm run build
npx playwright test
```

Start Playwright web server/fixture setup per its actual configuration and verify backend is reachable. Report execution results, not just that files were generated.

## 10. Implementation order and Antigravity tasks

1. Inspect existing frontend, reusable auth pages/components and lockfile. Report differences from READMEs; obtain approval before dependency/architecture changes.
2. Scaffold or reuse configuration and standard folders; implement typed API contract, Axios instance and schemas.
3. Create common UI components and responsive layout. Implement Home and application form with Jest/RTL.
4. Build result view using real response shape; protect one-time credentials, handle DOCUMENTS_REQUIRED and approved states; test both.
5. Implement first-time login + AuthContext/useAuth + protected route with tests.
6. Implement change PIN and success page with tests; connect backend and verify authorization.
7. Run frontend lint, typecheck, build, tests and Playwright E2E in parallel with backend test work. Fix relevant defects only.
8. Demo final journey. Optional dashboard and enhancements only when official scope requires or all mandatory features are stable.

### Copy-ready agent prompt

> Read the root, backend and frontend READMEs and inspect the existing frontend files before editing. Implement only the assigned SmartCredit page/feature using our standard folders, React + TypeScript + Tailwind, React Hook Form/Zod, typed Axios service and Context API when applicable. Preserve working naming and architecture. Reuse components without duplicating code, keep KISS, add short comments above key logic, and follow sensitive-data/one-time setup rules. Match actual backend API payloads; ask before changing contracts or dependencies. Add relevant Jest/React Testing Library tests during implementation and update Playwright coverage for completed journeys. Run targeted tests/typecheck/lint/build and report changed files, actual results, pending work and assumptions. Do not claim unexecuted tests passed.

## 11. Final output and demo acceptance

- Responsive website with Home, Apply, Result, First-Time Login, Change PIN and Success pages.
- End-to-end approved workflow uses real backend and database, with one-time synthetic credentials, correct score/limit and successful PIN activation.
- Documents-required workflow shows no generated card/PIN.
- Validations, errors, loading, duplicate-submission guard and authorization work; no credential leaks.
- Backend verifies security regardless of frontend route guards.
- Jest, React Testing Library and Playwright tests cover critical behavior and actually run.
- Explain actual code flow: Application form -> schema -> service -> axiosInstance -> backend -> result; FirstTimeLoginPage -> AuthContext/authService -> backend -> setup token -> ProtectedRoute -> ChangePinPage -> cardService -> backend -> clear state.
- Srinu should identify exact implemented files and method/line references from workspace and be ready for live changes. This README is a plan, not evidence that code has been implemented or tests passed.

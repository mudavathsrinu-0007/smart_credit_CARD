# SmartCredit — Digital Credit Card Application System

Java Full Stack | HCL hackathon practice | Project implementation guide

## 1. Source and scope

Source: `hcltech-hackathon-problem-statement-sanitized.pdf` (a sanitized summary, not the official HCL document). Confirm the official statement and grading rules before starting. This README is the project-wide contract; [backend/README.md](backend/README.md) and [frontend/README.md](frontend/README.md) contain implementation details.

- **Required:** Explicitly described by the PDF.
- **Project decision:** Our recommended implementation to satisfy the requirements; subject to official clarification.
- **Optional:** Only after all mandatory flows pass.

## 2. Problem statement

A sample bank needs a digital credit card application system for new customers. The solution must collect and validate customer information, calculate or retrieve a credit rating, decide eligibility, generate credentials for approved customers, and allow customers to replace their initial PIN after verifying card and identity information. Persist the required entities and record successful PIN changes for auditing.

## 3. Proposed solution and objectives

Build a responsive React customer portal backed by Java Spring Boot REST APIs and MySQL. Automate the four business flows on the server; enforce validation, error handling and consistent persistence. Deliver an end-to-end demonstration using synthetic data only.

### 3.1 Mandatory customer features

| ID | Feature | Acceptance criteria |
|---|---|---|
| F1 | Apply for a new card | Accept basic customer, employment, and identity document details; validate before triggering credit rating. |
| F2 | Credit rating | Retrieve an existing score when available; otherwise calculate and persist the score using salary and card count. |
| F3 | Credit card decision | Apply the defined decision/limit mapping; generate a unique card number and initial PIN only for approved applications. |
| F4 | First-time login and PIN change | Verify card number, temporary PIN and original identity document ID; validate new PIN and confirmation; update PIN and create an audit entry. |

Mandatory cross-cutting expectations: service boundaries, React frontend, Java backend, API gateway or equivalent routing, database persistence, mandatory-field/format/business validation, consistent error handling, unit tests where applicable, and JDK 8+ functional style where appropriate. Event-driven communication is useful where justified by the PDF; verify whether Kafka is compulsory in the official version.

### 3.2 Application inputs (project decisions)

- Personal: full name, email, phone number.
- Employment: employment type, employer name (required when applicable).
- Financial: annual salary in USD (decimal, non-negative), existing credit card count (whole number, non-negative).
- Identity: document type and document number (synthetic values). Allowed document types and formats must be agreed before coding.
- Keep the form minimal. Do not collect real banking records or identity documents.

### 3.3 Credit scoring rules

| Condition | Score |
|---|---:|
| Existing saved score | Reuse that score |
| Holds 2 or more credit cards | 300 |
| Annual salary greater than USD 200,000 | 500 |
| Annual salary USD 50,000–200,000 inclusive | 150 |
| Annual salary below USD 50,000 | 50 |

**Assumption requiring confirmation:** existing score wins; otherwise card count >= 2 takes precedence over salary because conditions overlap. Centralize this precedence in CreditRatingService; test it explicitly. Do not silently substitute a different scoring model. Exactly 50,000 and 200,000 are in the middle band.

### 3.4 Approval table

| Score | Application status | Card type | Limit (USD) |
|---:|---|---|---:|
| 500 | APPROVED | PLATINUM | 40,000 |
| 300 | APPROVED | GOLD | 20,000 |
| 150 | APPROVED | VISA | 10,000 |
| 50 | DOCUMENTS_REQUIRED | None | Not applicable |

Do not generate card or PIN for DOCUMENTS_REQUIRED. The PDF mentions rejection without defining a rejection score: do not invent one. Treat an unexpected stored score as a controlled data/configuration error; clarify official rules. Physical card/PIN delivery and subsequent document-review workflow are out of scope.

### 3.5 First-time PIN workflow

1. Customer enters synthetic card number, temporary PIN and original document ID.
2. Backend validates all three, card status, expiry and attempt limit.
3. Backend issues a short-lived, narrowly scoped verification session/token tied to the specific card.
4. Customer enters new PIN and confirmation; backend checks format, match and difference from temporary PIN.
5. Atomically replace PIN verifier, invalidate temporary PIN and verification session, mark card ACTIVE, and write audit entry.
6. Show success. A repeated PIN change using the old token or PIN must fail.

Project decision: PIN policy is a fixed length of four numeric digits for this demo, and the short-lived setup session is separate from any normal customer authentication. Use synthetic card data and display initial credentials once only in the approved demo result; never expose them through logs, history, persisted browser storage or later status requests. This is a demonstration, not production payment infrastructure.

### 3.6 Optional features / not required

- Customer dashboard: masked card details, credit limit, activation status; only if a separate secure normal login is implemented.
- Standard signup/login, admin/employee portal, manual review, email/SMS delivery: not mandatory; do not build unless requested.
- Docker/Jenkins, Swagger UI, Actuator, additional monitoring, Kafka, independently deployed microservices: add only when required by official statement or time permits. No real payment processing.

## 4. UI and customer journey

| Page | Required output |
|---|---|
| Home | Bank branding, Apply Now, First-Time Login |
| ApplyCardPage | Accessible application form; field errors and submitting state |
| ApplicationResultPage | Approval or documents-required result; score and limit when relevant; one-time synthetic credential display on approval |
| FirstTimeLoginPage | Card number, temporary PIN, document ID; safe verification errors |
| ChangePinPage | New PIN, confirmation; only accessible with valid setup session |
| SuccessPage | Confirmation without revealing any PIN |
| DashboardPage (optional) | Authorized masked card details |

Use a clean banking layout: navy, white and subtle gold, consistent typography and responsive forms. Mask all card numbers outside the one-time issuance demo. Provide loading, empty, error and success states; disable duplicate submission. A frontend route guard improves UX but never replaces backend authorization.

## 5. Technology stack

| Layer | Selected stack |
|---|---|
| Frontend | React, TypeScript, Vite, Tailwind CSS, React Router, React Hook Form, Zod, Axios, Context API |
| Backend | Java 21, compatible Spring Boot 4.x release, Maven, Spring Web, Spring Security, Spring Data JPA, Hibernate, Bean Validation, JWT (short-lived setup token), MySQL Driver |
| Database | MySQL, Workbench |
| Testing | JUnit 5, Mockito, MockMvc, Spring Security Test, DataJpaTest, SpringBootTest; Jest, React Testing Library, Playwright |
| Tools | Antigravity / VS Code agent, Git, GitHub, Postman |
| Optional | Kafka, Spring Cloud Gateway, Swagger/OpenAPI, SLF4J/Logback structured logs, Actuator, Docker, Jenkins |

Use dependency versions compatible with the generated project; do not assume a particular Spring Boot minor release is available. Preserve existing working versions after setup.

## 6. System architecture

**Default implementation:** modular monolith with four logically separate business services. Spring MVC controller routes provide the single HTTP entry point (our equivalent routing approach). If the official rubric requires an independent gateway or distributed services, obtain confirmation and use the alternative below.

```mermaid
flowchart TD
    UI[React customer portal] -->|REST / JSON| API[Spring MVC API routing + Spring Security]
    API --> APP[ApplicationService]
    APP --> SCORE[CreditRatingService]
    APP --> CARD[CardService]
    API --> AUTH[FirstTimeLoginService]
    API --> PIN[PinService]
    PIN --> AUDIT[AuditService]
    APP --> DB[(MySQL via repositories)]
    SCORE --> DB
    CARD --> DB
    AUTH --> DB
    PIN --> DB
    AUDIT --> DB
```

- Request path: browser -> security filter chain -> DispatcherServlet -> controller -> service -> repository -> JPA/Hibernate -> MySQL.
- Services own business rules; DTOs define API contracts; entities model persistence.
- Application, credit score and card creation are one transactional operation by default. PIN update and audit creation are one transactional operation.
- If independent services are mandatory: split application, credit rating, card activation and PIN management into deployable services behind a gateway; agreement on endpoint contracts, data ownership, authentication, idempotency and failure recovery must precede coding. Kafka events may include application ID, score decision and event ID; never raw identity/PIN/card data. Do not present this alternative as implemented unless actually built and tested.

## 7. Repository layout

```text
smart-credit/
├── README.md
├── backend/
│   ├── README.md
│   ├── pom.xml
│   ├── src/main/java/com/smartcredit/
│   ├── src/main/resources/
│   └── src/test/java/com/smartcredit/
└── frontend/
    ├── README.md
    ├── package.json
    ├── src/
    └── tests/
```

Maintain exactly these three project instruction READMEs. Use the detailed package/file plans in each child README. No unrelated boilerplate, duplicative utilities or unnecessary packages.

## 8. Database design

Create only the empty database in MySQL Workbench:

```sql
CREATE DATABASE smartcredit_db CHARACTER SET utf8mb4;
```

Connect Spring Boot using environment variables. Hibernate generates tables from entities in local development (`ddl-auto=update`). Do not manually create tables or use destructive schema settings. After startup verify tables, relationships, indexes and unique constraints with Workbench / SHOW CREATE TABLE. Use migrations for a real production project.

| Table | Core columns and constraints |
|---|---|
| customers | id PK, full_name, email, phone, employment_type, employer_name, annual_salary DECIMAL(15,2), existing_card_count INT, document_type, document_fingerprint, created_at; unique(document_type, document_fingerprint); non-negative financial fields |
| credit_applications | id PK, customer_id FK, status, created_at, decision_at; unique submission key (idempotency) |
| credit_scores | id PK, customer_id FK UNIQUE, score, calculated_at |
| credit_cards | id PK, application_id FK UNIQUE, customer_id FK, card_number_fingerprint UNIQUE, last_four, card_type, credit_limit DECIMAL(15,2), pin_verifier, status, temporary_pin_expires_at, failed_attempts, locked_until, setup_token_version, created_at, activated_at |
| audit_logs | id PK, customer_id FK, card_id FK, action, created_at, correlation_id |

Relationships: Customer 1:N Applications; Customer 1:0..1 CreditScore; Application 1:0..1 CreditCard; Customer 1:N Cards (no unique constraint on `credit_cards.customer_id`, allowing a customer to hold multiple cards from separate eligible applications); Card 1:N AuditLog. Enforce customer consistency on cards; use foreign keys and appropriate indexes. Use string enums, BigDecimal for money, timestamps in UTC. Do not store raw PIN or raw identity values; keyed fingerprints permit lookup without exposing values. Raw synthetic card number is returned once at approved issuance, never needed for later general display.

## 9. API contract (agreed MVP)

| Method | Path | Access / outcome |
|---|---|---|
| POST | /api/applications | Public or `ACCOUNT_AUTH` (links application to authenticated account); 201 with app ID, score, status, card type/limit and one-time synthetic credentials on approved issuance |
| GET | /api/applications/me | Valid `ACCOUNT_AUTH` session; 200 with customer application history (`applicationId`, `status`, `createdAt`, `decisionAt`) |
| POST | /api/auth/register | Public; 201 and `ACCOUNT_AUTH` JWT for new customer account |
| POST | /api/auth/account-login | Public; 200 and `ACCOUNT_AUTH` JWT via email & password; generic 401 on failure, 429 on lockout |
| POST | /api/auth/first-time-login | Public, rate-limited; 200 and short-lived scoped setup session; generic 401 on invalid verification |
| POST | /api/auth/login | Public; 200 and `CUSTOMER_AUTH` JWT for activated (`ACTIVE`) cards using card number and updated PIN; generic 401 on failure, 429 on lockout |
| POST | /api/cards/change-pin | Valid setup session for verified card only; 200/204 on success, 400 invalid PIN, 401/403 unauthorized |
| GET | /api/customers/me | Valid `CUSTOMER_AUTH` session; 200 with safe customer profile, score, and masked cards |
| GET | /api/cards/me | Valid `CUSTOMER_AUTH` session; 200 with masked card summaries for the authenticated customer |
| POST | /api/auth/logout | Clear/invalidate active `PIN_SETUP` or `CUSTOMER_AUTH` session; 204 |

Optional: GET /api/applications/{id} only with proof of ownership, GET /api/cards/me and GET /api/credit-scores/me only with distinct authorized normal session. No public listing of applications/cards. Credit rating and approval are internal server operations. For stateless JWT use bearer header held in memory for the short-lived demo flow; no localStorage/sessionStorage. If HttpOnly cookies are chosen instead, implement appropriate CSRF and cookie configuration. Do not mix approaches.

Responses: use stable DTOs; errors carry status, safe message, code, fieldErrors when relevant and correlation ID. Status conventions: 400 validation, 401 invalid authentication, 403 insufficient scope, 404 authorized resource not found, 409 duplicate/conflict, 429 attempt limit, 500 sanitized unexpected error. Duplicate submissions never generate extra cards or replay temporary credentials.

## 10. Security and data handling

- Synthetic data only, HTTPS outside local development, explicit CORS origin, environment variables for secrets, never commit secrets or production credentials.
- Temporary PIN generated by SecureRandom. Use adaptive salted verifier (e.g. BCrypt with a separately managed server-side pepper), constant-time comparison where appropriate, expiry and persistent attempt limits. Low-entropy PINs require strong online abuse protection; this is not production card processing.
- Keyed fingerprints for card/document lookup; separate secret keys from JWT signing secrets. Restrict returned data and never log PIN, document number, card number, token, salary or personal information.
- Scope setup authorization to one card and one purpose; invalidate on success and expiry; guard replay and concurrent updates. Validate on server even if frontend validates.
- Use safe audit metadata only. Sanitized exception responses; no raw stack traces in API body.
- Never use an ordinary signup/login module unchanged for card/PIN authentication.

## 11. Implementation order and team plan

Assumption: four hours, four members, target three hours build + one hour prep.

| Time | Work |
|---|---|
| 0–15 min | Read official problem, clarify priorities, agree API payloads, precedence and tests; assign roles |
| 15–35 min | Create empty DB, generate Spring Boot and React projects, connect/verify, scaffold packages |
| 35–125 min | Parallel feature work: build service/controller/UI with tests alongside each completed feature |
| 125–160 min | Integrate API and frontend; run end-to-end flows and fix failures |
| 160–180 min | Final tests, regression, clean build, demo data, Git commit |
| 180–240 min | Demo rehearsal, individual code identification, workflow, counter questions and live changes |

Roles: Srinu — authentication, first-time PIN verification/change, security, frontend AuthContext and protected route; member 2 — application + DB; member 3 — rating + approval + card creation; member 4 — React pages/forms and integration. Each owns tests for their own code. Coordinate shared files (pom.xml, package.json, API types, security config, routes) with one owner to avoid conflicting agent edits.

Backend build order: enums -> entities -> repositories -> DTOs -> exceptions -> config/security -> services -> controllers; tests beside each feature. Frontend: scaffold/config/types/schemas -> API/services -> shared components -> feature pages -> context/routes -> testing/integration. First deliver a thin end-to-end application slice, then remaining flows.

## 12. Parallel testing and acceptance

Backend: JUnit/Mockito for scoring, approval, PIN logic; MockMvc for controller/validation/security; DataJpaTest for relationships/constraints; SpringBootTest for workflow transactions. Frontend: Jest for helpers/schemas, React Testing Library for forms/results, Playwright for complete user journey using isolated synthetic fixtures.

Mandatory demo cases: salary >200k -> Platinum; exactly 200k -> Visa; exactly 50k -> Visa; below 50k -> documents required; >=2 cards -> Gold; existing score reused; invalid input rejected; valid initial credentials -> PIN change + audit; mismatched confirmation rejected; reused old PIN/setup token rejected; invalid identity/expired/locked setup denied; duplicate application produces no extra card. Verify DB contents without exposing sensitive data.

## 13. Local run order (Windows PowerShell)

Prerequisites: Java 21, compatible Maven wrapper, Node LTS supported by the selected Vite version, MySQL running; database and least-privilege local DB user provisioned. Set secrets in the backend terminal before starting (see backend README). Commands are examples, not a claim that starter files already exist.

Terminal 1 from root:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Terminal 2 from root:

```powershell
cd frontend
npm install
npm run dev
```

Backend default port 8080; frontend default 5173. Verify actual terminal URLs. Before final demo run backend `.\mvnw.cmd test` and frontend `npm test -- --runInBand`, `npm run typecheck`, `npm run lint`, `npm run build`, `npx playwright test` after setup. Use `./mvnw` on Unix-like shells.

## 14. Antigravity agent instructions (apply to all tasks)

1. Read all three READMEs and inspect the actual existing code first.
2. Work on the requested feature only; maintain existing architecture and names. Reuse compatible classes/components; do not create duplicates.
3. Keep KISS, readable naming, separation of concerns and small methods. Add short meaningful comments above important logic blocks (scoring precedence, validation, security, transaction, audit). No line-by-line noise.
4. Do not change working dependencies, config, security, database design or unrelated files without approval. Flag ambiguity before implementing. Never expose or hardcode secrets.
5. Coordinate parallel edits through feature ownership/branches. Update the agreed API contract before changing request/response fields.
6. Write relevant happy-path and negative tests during implementation, not as a late blanket task.
7. After each task run targeted tests, compile/typecheck, explain changed files and key logic, report actual failures or blockers and remaining work. Never claim a test passed unless executed.
8. Prepare code-identification notes: file, method, actual lines after inspection, concept, request/data flow and counter questions.

### Agent starter prompt

> Implement SmartCredit according to the three READMEs. First inspect existing files and report the current structure, compatible dependencies, missing requirements and a scoped plan. Do not begin unrelated changes. Build only the assigned feature, with meaningful tests during development. Preserve working code, maintain naming/KISS/security rules, and report exact changed paths, actual commands, test results and any assumptions. Ask before changing dependencies, schema, auth model or architecture.

## 15. Definition of done / final output

- A working application submission, rating, decision, card issuance and PIN setup journey with synthetic data.
- MySQL records persist correctly; approved applications have exactly one card; documents-required applications have none.
- PIN transition and audit entry succeed atomically; sensitive data is not exposed; errors are consistent.
- Clean backend/frontend build and mandatory feature tests pass; results are recorded honestly.
- Responsive customer portal and a repeatable demo, with clear role ownership and short code walkthrough.
- No optional feature blocks mandatory delivery.

This document is a build specification, not a completed or tested application.

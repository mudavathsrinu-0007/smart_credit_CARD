# SmartCredit — Backend Implementation Guide

Read the [root README](../README.md) first. This document specifies the Spring Boot backend. Do not create a different project architecture or introduce extra business requirements.

## 1. Responsibilities and stack

Implement four required business flows: application, credit rating, approval/card generation and first-time PIN setup/audit. Use Java 21, a compatible Spring Boot 4.x release, Maven, Spring Web, Spring Data JPA, Hibernate, MySQL Connector/J, Bean Validation, Spring Security and a compatible JWT library. Use JUnit Jupiter, Mockito, MockMvc, Spring Security Test and JPA/integration test support. SLF4J logging is built into typical Spring Boot setups; structured logs, Actuator, OpenAPI, Kafka and a separate gateway are enhancements unless the official rubric specifically mandates them.

Use Spring Initializr to generate Maven/Jar project with group `com`, artifact `smartcredit`, package `com.smartcredit`, Java 21. Select Web MVC, Data JPA, Security, Validation and MySQL Driver; add test support. Add a compatible JWT library only after inspecting generated pom.xml. No unsupported version guesses.

## 2. Architecture and responsibilities

Use our standard nine packages (DTO request/response subpackages). Spring MVC routing provides the single REST entry point; controllers delegate into service classes; services use repositories. No controllers calling repositories directly, frontend-sensitive security decisions or entities returned directly as JSON.

```text
backend/
├── README.md
├── pom.xml
├── mvnw
├── mvnw.cmd
├── .mvn/
└── src/
    ├── main/
    │   ├── java/com/smartcredit/
    │   │   ├── SmartCreditApplication.java
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java
    │   │   │   └── CorsConfig.java
    │   │   ├── controller/
    │   │   │   ├── ApplicationController.java
    │   │   │   ├── AuthController.java
    │   │   │   └── PinController.java
    │   │   ├── dto/
    │   │   │   ├── request/
    │   │   │   │   ├── ApplicationRequest.java
    │   │   │   │   ├── FirstTimeLoginRequest.java
    │   │   │   │   └── ChangePinRequest.java
    │   │   │   └── response/
    │   │   │       ├── ApplicationResponse.java
    │   │   │       ├── AuthResponse.java
    │   │   │       ├── CardResponse.java
    │   │   │       └── ErrorResponse.java
    │   │   ├── entity/
    │   │   │   ├── Customer.java
    │   │   │   ├── CreditApplication.java
    │   │   │   ├── CreditScore.java
    │   │   │   ├── CreditCard.java
    │   │   │   └── AuditLog.java
    │   │   ├── enums/
    │   │   │   ├── ApplicationStatus.java
    │   │   │   ├── CardType.java
    │   │   │   ├── CardStatus.java
    │   │   │   ├── DocumentType.java
    │   │   │   └── EmploymentType.java
    │   │   ├── exception/
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   ├── DuplicateResourceException.java
    │   │   │   └── InvalidPinException.java
    │   │   ├── repository/
    │   │   │   ├── CustomerRepository.java
    │   │   │   ├── ApplicationRepository.java
    │   │   │   ├── CreditScoreRepository.java
    │   │   │   ├── CreditCardRepository.java
    │   │   │   └── AuditLogRepository.java
    │   │   ├── security/
    │   │   │   ├── JwtService.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   └── CredentialProtectionService.java
    │   │   └── service/
    │   │       ├── ApplicationService.java
    │   │       ├── CreditRatingService.java
    │   │       ├── CardService.java
    │   │       ├── FirstTimeLoginService.java
    │   │       ├── PinService.java
    │   │       └── AuditService.java
    │   └── resources/
    │       └── application.properties
    └── test/java/com/smartcredit/
        ├── controller/
        │   ├── ApplicationControllerTest.java
        │   ├── AuthControllerTest.java
        │   └── PinControllerTest.java
        ├── service/
        │   ├── ApplicationServiceTest.java
        │   ├── CreditRatingServiceTest.java
        │   ├── CardServiceTest.java
        │   ├── FirstTimeLoginServiceTest.java
        │   └── PinServiceTest.java
        ├── repository/
        │   └── CreditCardRepositoryTest.java
        ├── security/
        │   └── JwtAuthenticationFilterTest.java
        └── integration/
            └── CreditCardWorkflowIT.java
```

Only create classes that are needed: e.g. CORS may be configured in SecurityConfig rather than a separate CorsConfig; use one approach. Optional normal-login/dashboard controllers/DTOs belong in the existing packages if later approved. CustomUserDetailsService from the reusable email/password starter is not required for this card-scoped verification flow; use it only if actually implementing standard account authentication.

| Package | Responsibility |
|---|---|
| config | Security and explicit origin configuration |
| controller | HTTP contracts, @Valid, ResponseEntity |
| dto | API boundary: separate request/response objects |
| entity | JPA mapping and persistence constraints |
| enums | Named status, card type, document/employment categories |
| exception | Centralized safe error responses |
| repository | JpaRepository and required lookup/locking queries |
| security | JWT scope/expiry/signature verification, credential protection |
| service | Business decisions, transactions, auditing |

## 3. Naming and coding standards

- Java classes PascalCase, methods/variables camelCase, constants UPPER_SNAKE_CASE; package names lowercase.
- Table/column names snake_case; use plural table names as in root README.
- Constructor injection, immutable dependencies, @Service/@Repository/@RestController where appropriate. Avoid field injection and redundant abstractions.
- Prefer explicit if/else for small score rule sets. Use Java functional features such as Optional, method references or streams where they improve readability, not to satisfy a quota.
- BigDecimal for USD money, compareTo for boundaries; never float/double for money. EnumType.STRING; UTC Instant timestamps.
- Use short comments above important logic blocks. Do not scatter business rules through controllers or duplicate validation logic.
- DTO mapping should explicitly exclude credentials, fingerprints and internal security fields from generic responses.

## 4. Database setup and entity mappings

Step 1: create only `smartcredit_db` in MySQL Workbench; no manual CREATE TABLE scripts. Provision an authorized local DB user; keep DB credentials outside Git.

Suggested `application.properties` (local development):

```properties
spring.application.name=smartcredit
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/smartcredit_db}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
spring.jpa.show-sql=false
server.port=8080
smartcredit.jwt.secret=${JWT_SECRET}
smartcredit.security.pin-pepper=${PIN_PEPPER}
smartcredit.security.lookup-key=${LOOKUP_KEY}
smartcredit.frontend.origin=${FRONTEND_ORIGIN:http://localhost:5173}
```

Generate independent strong random signing, verifier-pepper and lookup keys; never reuse the same value. Agree their encoding with the actual JWT and credential libraries. No production secrets, placeholder defaults or SQL parameter logging. For tests use a separate test profile with isolated synthetic data, compatible database/test container when feasible, and disposable test-only secrets; never run schema-destructive tests against the development database.

| Entity | Key mapping / constraints |
|---|---|
| Customer | id PK, identity fingerprint + document type unique; required contact/employment fields; salary decimal and card count non-negative |
| CreditApplication | ManyToOne Customer; unique submission key; status and decision timestamps |
| CreditScore | OneToOne Customer with unique customer_id; numeric score; calculated timestamp |
| CreditCard | OneToOne CreditApplication (unique application_id); ManyToOne Customer; unique card-number fingerprint; last four; card type, credit limit, PIN verifier, status, expiry, attempts, lock, setup token version, activated_at |
| AuditLog | ManyToOne Customer and CreditCard; action, correlation ID, UTC timestamp; no raw PII/secrets |

Align names/fields with root README. Add a unique constraint and sensible indexes to lookup fields; use database uniqueness in addition to application checks. Test all relationships and constraints after Hibernate generates tables. For money/check constraints, use suitable database/JPA constraints where supported and service validation regardless.

## 5. DTOs and REST contracts

Agree these JSON shapes with frontend before coding. All examples are synthetic; no real identity/card data. camelCase JSON.

### POST /api/applications — public

Request:
```json
{
  "fullName": "Demo Customer",
  "email": "demo@example.test",
  "phone": "0000000000",
  "employmentType": "EMPLOYED",
  "employerName": "Demo Company",
  "annualSalary": 250000,
  "existingCardCount": 0,
  "documentType": "DEMO_ID",
  "documentNumber": "DEMO-001",
  "submissionKey": "64fccf01-d939-4df2-b188-a67b481d0fc6"
}
```

Define allowable employment/document types together (DEMO_ID is a suggested synthetic type), reasonable length/format constraints, and agree the actual phone format before agent work. Do not collect unsupported personal fields. Use @NotBlank, @Email, @Size, @NotNull, @PositiveOrZero, @Digits and custom/cross-field validation where required.

201 approved response:
```json
{
  "applicationId": 101,
  "status": "APPROVED",
  "creditScore": 500,
  "cardholderName": "Demo Customer",
  "cardType": "PLATINUM",
  "creditLimit": 40000,
  "maskedCardNumber": "•••• •••• •••• 1234",
  "demoCardNumber": "<one-time synthetic number>",
  "temporaryPin": "<one-time synthetic PIN>"
}
```

For DOCUMENTS_REQUIRED, return application ID/status/creditScore with card fields omitted (or consistently null, agreed with frontend). Never send credentials in later GET/list responses. Set Cache-Control: no-store, avoid server/client logging of issuance response, and return conflict on repeated submission key without revealing credentials.

### POST /api/auth/first-time-login — public

```json
{"cardNumber":"<synthetic card number>","temporaryPin":"<PIN>","documentNumber":"DEMO-001"}
```

On successful verification:
```json
{"accessToken":"<short-lived setup token>","expiresIn":300,"scope":"PIN_SETUP"}
```

Project decision: five-minute token expiry, configurable initial PIN expiry and persistent throttling. Authentication errors must not reveal which submitted credential is wrong. Return 401 generic failure, 429 when throttled; no broad login session.

### POST /api/cards/change-pin — requires PIN_SETUP scope

Authorization: Bearer setup token.
```json
{"newPin":"<new 4 digits>","confirmPin":"<same 4 digits>"}
```
Return 204 on successful update. Reject mismatched, invalid or unchanged PIN and invalid/expired/replayed setup tokens. Card identity comes from verified token, not request body.

### POST /api/auth/register and POST /api/auth/account-login — public

- `POST /api/auth/register`: accepts `{"fullName", "email", "password"}`, stores BCrypt password hash in `customer_accounts`, returns `201` with `ACCOUNT_AUTH` JWT (`409` on duplicate email).
- `POST /api/auth/account-login`: accepts `{"email", "password"}`, enforces persistent lockout (`429`), returns `200` with `ACCOUNT_AUTH` JWT.
- `GET /api/applications/me`: requires `ACCOUNT_AUTH` scope, returns application history for the authenticated account's linked customer.

### POST /api/auth/login — public

```json
{"cardNumber":"<synthetic card number>","pin":"<updated 4-digit PIN>"}
```

On successful authentication (requires `CardStatus.ACTIVE` and matching PIN verifier):
```json
{"accessToken":"<customer-scoped JWT>","expiresIn":900,"scope":"CUSTOMER_AUTH"}
```

Enforces persistent failed attempt tracking (`429` on lockout) and `customerTokenVersion` revocation on logout.

### GET /api/customers/me and GET /api/cards/me — requires CUSTOMER_AUTH scope

Authorization: Bearer customer token. Returns safe customer profile fields (`fullName`, `email`, `phone`, `employmentType`, `employerName`, `creditScore`) and masked card summaries (`•••• •••• •••• 1234`, `cardType`, `creditLimit`, `status`, `activatedAt`).

### POST /api/auth/logout

Invalidate the server-side `PIN_SETUP` or `CUSTOMER_AUTH` token version, if present; return 204. Frontend clears token/state. Keep protected methods scoped to the specific card/customer.

### Consistent error response

```json
{
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Please correct the highlighted fields.",
  "fieldErrors": {"annualSalary":"Must be non-negative"},
  "correlationId": "demo-correlation-id"
}
```

Use GlobalExceptionHandler for validation, domain exceptions, safe unexpected errors and conflict handling. Authentication/authorization errors originating in the filter chain use AuthenticationEntryPoint/AccessDeniedHandler as appropriate with the same error shape. Never echo sensitive user input in errors.

## 6. Service implementation workflows

### ApplicationService — F1

- Validate input before storing; normalize fields and lookup customer using document-type + keyed fingerprint.
- Do not overwrite an existing customer record solely because someone submitted a matching identity. For a conflicting identity/details combination require a controlled conflict/verification flow; avoid customer enumeration.
- Check idempotency key and prevent duplicate card creation under concurrency with transaction/DB constraint.
- Persist customer (if new) and application; call CreditRatingService then CardService; return DTO response.
- Application, score and approved card creation happen in one transaction. Unexpected failure rolls back; no partially approved application.

### CreditRatingService — F2

- Reuse allowed existing score without recalculation.
- Otherwise, if existingCardCount >= 2 return 300; else if annualSalary > 200000 return 500; else if annualSalary >= 50000 return 150; otherwise return 50.
- Persist exactly one score per customer and handle concurrent creation.
- This precedence is an assumption from root README, not an official resolution. Centralize it and test boundary values.

### CardService — F3

Map scores 500 -> PLATINUM / 40000; 300 -> GOLD / 20000; 150 -> VISA / 10000; 50 -> DOCUMENTS_REQUIRED, no card.
- Approved: generate a unique synthetic card identifier and cryptographically random temporary PIN, store keyed card fingerprint and last four, salted adaptive PIN verifier, expiry, attempts and PENDING_PIN status. No real PAN issuer integration; use only non-routable demo data clearly marked as synthetic.
- Enforce one card per application and uniqueness under collision/concurrent requests; do not repeatedly expose or regenerate the temporary PIN.
- Unexpected scores: controlled error; no invented rejection threshold.

### FirstTimeLoginService and JwtService — F4 verification

- Normalize card number for lookup and compare original document fingerprint; verify PIN securely without exposing which credential failed.
- Require PENDING_PIN, unexpired temporary PIN, and available attempt budget. Persist failed attempts across failed requests (ensure exception rollback does not undo attempt recording); rate-limit by card/account and source, with generic responses.
- Issue signed, short-lived token containing minimal claims (card identifier, purpose PIN_SETUP, expiry, token version, unique token ID); never raw credentials or user PII. Token must be checked against current card state/version and scope on protected calls.
- SecurityConfig allows only explicit public endpoints; other endpoints default deny or authenticated with appropriate authorization. Local CORS only for agreed frontend origin. In-memory bearer auth with no cookie authentication avoids ambient cookie CSRF; if cookie auth is adopted, re-enable/design CSRF before use. Use stateless Spring Security session policy for JWT; database state enforces revocation.

### PinService and AuditService — F4 change

- Verify authenticated setup token, card state, token expiry/version, PIN format, confirmation equality and difference from old PIN.
- Lock card row or use optimistic versioning; re-check preconditions inside transaction. Replace PIN verifier, set ACTIVE, clear expiry/attempt state and invalidate setup token version.
- Add audit event PIN_CHANGED in the same transaction. On audit failure roll back PIN change. Replay/concurrent requests cannot both succeed.
- Logout revokes/increments setup token version for that card. Record only safe audit fields.
- No plain PIN storage, no reversible PIN encryption as a substitute for a verifier. Protect low-entropy PINs with separate pepper, adaptive hashing, attempt controls and expiration. Do not claim production banking compliance.

## 7. Layer-based testing — implement alongside code

| Layer | Technology | Test cases |
|---|---|---|
| Service | JUnit 5 + Mockito | Existing score reused; 2+ cards precedence; salary boundaries; mapping/limits; documents-required creates no card; unique issuance; audit invoked; failed verification |
| Controller | MockMvc | 201 success; validation 400; duplicate 409; generic safe 401; 403 wrong scope; 429 throttling; 204 PIN change |
| Repository | @DataJpaTest | Unique document, score per customer, application/card, card fingerprint; foreign keys; query methods |
| Security | Spring Security Test + MockMvc | Missing, invalid, expired token; wrong scope/card; replay; correct scope; safe 401/403 |
| Integration | @SpringBootTest + MockMvc | Full submit -> approval -> login -> change PIN -> audit; docs-required; rollback on failure; concurrent PIN changes/duplicate issuance |

Use compatible Spring Boot test annotations/imports for the generated version; inspect actual dependencies rather than guessing. Configure `*IT` tests to run in Maven verify (Failsafe or agreed equivalent) or rename to `*Test` to be discovered by Surefire; ensure actual test execution rather than naming alone.

Representative parameterized credit scoring data:

| Salary | Cards | Existing score | Expected |
|---:|---:|---|---:|
| 200001 | 0 | absent | 500 |
| 200000 | 0 | absent | 150 |
| 50000 | 0 | absent | 150 |
| 49999.99 | 0 | absent | 50 |
| 250000 | 2 | absent | 300 |
| 10000 | 2 | absent | 300 |
| 250000 | 0 | 150 | 150 |

For PIN tests include success, bad card/identity/PIN, expiry, persistent attempt limits, mismatched confirmation, same PIN, one-time token replay, invalid scope, audit failure rollback. Never use real personal details. Tests assert state and absence of credential leaks, not just status codes.

## 8. Agent implementation sequence

1. Inspect existing pom.xml, source paths, active profiles and reusable auth starter if present; summarize compatibility and propose scope.
2. Empty DB setup and Spring Boot startup; verify health/startup without changing existing unrelated files.
3. Enums + entities, then repositories + DTOs; verify generated schema and compile.
4. Exceptions + config/security baseline; explicit endpoint allowlist.
5. Implement ApplicationService + CreditRatingService with unit tests, then CardService with tests; expose application controller and MockMvc tests.
6. Implement credential verification/JWT and change PIN/audit with tests; expose AuthController/PinController and security tests.
7. Connect frontend using agreed API contract. Integration tests, clean build and demo.
8. Optional enhancements only after mandatory tests pass.

For each stage the agent must inspect first, change only scoped files, reuse existing working classes/names, avoid unnecessary dependencies, write short comments above important logic, and report changed paths, commands, test results and risks. Ask before changing security, dependencies, schema or public APIs.

## 9. Terminal commands (Windows PowerShell)

Run from backend directory after project generation. Start MySQL separately.

```powershell
java -version
.\mvnw.cmd -version
$env:DB_USERNAME = "<your local DB user>"
$env:DB_PASSWORD = "<your local DB password>"
$env:JWT_SECRET = "<locally generated signing secret>"
$env:PIN_PEPPER = "<independent strong random secret>"
$env:LOOKUP_KEY = "<independent strong random lookup key>"
.\mvnw.cmd spring-boot:run
```

Use secure local environment provisioning instead of pasting real secrets into shared terminals or agent/chat prompts. The values above are placeholders only.

```powershell
.\mvnw.cmd test
.\mvnw.cmd "-Dtest=CreditRatingServiceTest" test
.\mvnw.cmd verify
```

Use `./mvnw` on Unix-like systems. If no wrapper exists, use installed Maven (`mvn`) after checking version. Confirm integration-test plugin/discovery configuration. Run with the test database exclusively. Optional Actuator health URL is available only if the dependency and endpoint are configured.

## 10. Logging, monitoring and final demonstration

Use SLF4J within relevant classes. INFO for lifecycle/decision status with non-sensitive IDs, WARN for blocked business/security events without secrets, ERROR for unexpected failures with safe correlation metadata. No raw request body, card number, PIN, JWT, document ID, salary or email logs. Optional Actuator: expose only appropriate health information; avoid broad public management endpoints.

Show successful application and rating, approved card, credential verification, new PIN + audit, then documents-required and rejection of invalid inputs/replays. Verify database rows safely; ensure no raw PIN/identity stored. Prepare Srinu's security walkthrough: SecurityConfig -> JwtAuthenticationFilter -> JwtService -> AuthController -> FirstTimeLoginService -> PinController -> PinService -> AuditService/repositories. Explain actual methods and lines after inspecting implemented code, not hypothetical source.

Definition of done: backend starts; generated schema verified; scoped API contracts integrated; relevant automated tests actually pass; no sensitive output or unrelated changes; report any failures honestly.

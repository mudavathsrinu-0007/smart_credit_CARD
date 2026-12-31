# SmartCredit Frontend

React and TypeScript frontend for the SmartCredit card application.

## Prerequisites

- Node.js 22 or later
- A running SmartCredit backend API

## Setup

```powershell
npm ci --legacy-peer-deps
Copy-Item .env.example .env
npm run dev
```

Set `VITE_API_BASE_URL` in `.env` to the backend API base URL. The example
configuration expects the API at `http://localhost:8080/api`.

## Validation

```powershell
npm test -- --runInBand
npm run build
npm run lint
```

The Jest suite covers frontend validation, formatters, authentication flows,
and API error normalization. Playwright browser tests can be run with:

```powershell
npm run test:e2e
```

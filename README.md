# MoneyMind

**AI-powered personal finance app that grows into a full Chartered-Accountant accounting platform** — budgets, goals and multi-currency wallets on the front, a double-entry ledger with GST, TDS, invoicing, payroll and compliance tooling underneath.

Built with **Spring Boot + React (TypeScript)**, with an optional **Capacitor Android** app.

![Dashboard](docs/screenshots/dashboard.png)

---

## ✨ Features

### Personal finance
- Multi-currency **wallets** (bank, cash, card, savings, investment) with live net worth
- **Transactions** (income / expense / transfer, cross-currency aware), **categories** (hierarchical)
- **Budgets**, **savings goals**, **loans**, and **recurring** transactions
- **Analytics** (trends, category breakdown, savings rate) and PDF/CSV **reports**

### AI & automation
- **AI financial assistant** and insights (Anthropic Claude via the AI gateway)
- **Smart Import** — paste or auto-forward a **Google Pay / UPI** message and it's parsed into a transaction (LLM + regex fallback)
- **AI agents** that surface findings across budgets, savings, tax and investments

### 🧾 CA / Accounting suite (India)
- **Double-entry ledger** — chart of accounts, journal, **trial balance** (always balances), opening-balance backfill, manual journal entries
- **Financial statements** — Profit & Loss and Balance Sheet generated from the ledger
- **Tax & GST** — GST/HSN/deduction tagging, **Tax Summary**, **income-tax estimator** (old vs new regime), **GSTR-2B** ITC reconciliation, **TDS** tracker, **Tally** + CSV export
- **Compliance calendar** — GST / TDS / advance-tax / ITR / ROC due-date reminders
- **Invoicing & receivables**, **payroll** (PF / ESI / PT / TDS), **fixed assets & depreciation**, **inventory** (weighted-average cost)
- **Notices & litigation** tracker, **document vault** (Form 16, 26AS, statements), immutable **audit trail**

### Security & platform
- JWT auth, **Google OAuth**, **2FA (TOTP)** with backup codes, password reset
- Flyway-managed schema (H2 for local dev, PostgreSQL for production)
- **Capacitor** Android build of the same web app

| Financial statements (from the ledger) | Tax reports & estimate |
|---|---|
| ![Financial statements](docs/screenshots/financial-statements.png) | ![Tax reports](docs/screenshots/tax-reports.png) |

---

## 🧱 Tech stack

| Layer | Tech |
|---|---|
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios |
| Backend | Java 21, Spring Boot, Spring Security (JWT), Spring Data JPA, Flyway |
| Database | H2 (local dev, file-based) · PostgreSQL (production) |
| AI | Anthropic Java SDK (Claude) |
| Mobile | Capacitor (Android) |
| Infra | Docker + docker-compose |

---

## 🚀 Getting started

### Prerequisites
- **JDK 21+**, **Node 18+** (npm)
- (Optional) Docker, for the one-command Postgres stack

### Run locally (no Docker) — recommended

The backend has a `local` profile that uses a file-based **H2** database, so no Postgres is needed.

```bash
# 1. Backend  →  http://localhost:8080/api
cd budget-platform/apps/api-server
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 2. Frontend →  http://localhost:5173  (proxies /api to :8080)
cd budget-platform/apps/web-app
npm install
npm run dev
```

Open **http://localhost:5173**, register an account, and explore.

### Run with Docker (PostgreSQL)

```bash
cd budget-platform
docker compose up --build
# web → http://localhost:3000 · api → http://localhost:8080 · postgres → 5432
```

---

## ⚙️ Optional configuration

All optional — the app degrades gracefully without them.

| Variable | Enables |
|---|---|
| `ANTHROPIC_API_KEY` | High-quality AI assistant, insights & Smart-Import parsing (falls back to a local echo/regex otherwise) |
| `VITE_GOOGLE_CLIENT_ID` + `GOOGLE_CLIENT_ID` | Google sign-in (shows a placeholder button until set) |
| `JWT_SECRET` | Production JWT signing key (the `local` profile ships a dev-only key) |
| `CORS_ALLOWED_ORIGINS` | Allowed browser origins in production |

---

## 📱 Android app (Capacitor)

The web app is wrapped with Capacitor. See **[apps/web-app/MOBILE.md](budget-platform/apps/web-app/MOBILE.md)** for the full build/run guide.

```bash
cd budget-platform/apps/web-app
npm run mobile:sync          # build web + copy into the native project
npm run mobile:open:android  # open in Android Studio → Run
```

---

## 📂 Project structure

```
budget-platform/
├── apps/
│   ├── api-server/     # Spring Boot backend (modules: transaction, ledger, journal, tax,
│   │                   #   gst2b, invoice, payroll, asset, inventory, compliance, vault, …)
│   │   └── src/main/resources/db/migration/   # Flyway migrations V1–V32
│   └── web-app/        # React + Vite frontend (pages/, components/, services/api/)
│       └── android/    # Capacitor Android project
└── docker-compose.yml  # postgres + api + web
```

---

## 📝 Notes

- The dev profile commits a **scoped, dev-only** JWT secret (safe — production uses `JWT_SECRET`).
- Some CA features are **computation + UI only** where the real workflow requires a government/ICAI integration (e.g. GST e-invoice/return filing, TRACES, MCA/ROC, UDIN, AIS import) — the numbers and forms are produced; live submission needs those external connections.

---

<sub>Built with ❤️ for people who want to actually understand their money — and the accountants who keep the books.</sub>

# StudentClaim

> Scholarship discovery and eligibility matching portal for **Karnataka B.E. / B.Tech** students.

> **Project Status:** Pre-implementation / architecture phase. This repository currently contains documentation and configuration scaffolding only — no frontend or backend source code has been created yet.

## Overview

Engineering students in Karnataka often miss scholarships or struggle to confirm eligibility across fragmented state, central, institutional, and private portals (such as SSP Karnataka, DTE, AICTE/NSP, and CSR foundations). **StudentClaim** simplifies discovery into a guided **3-step flow** backed by a transparent, deterministic eligibility rule engine.

## Core 3-Step Flow

1. **Login / Register**
   Create an account or sign in securely so profile inputs, draft wizard progress, and matched scholarships persist across sessions.
2. **Onboarding Wizard**
   Complete a structured profile tailored to Karnataka B.E./B.Tech eligibility rules:
   - Academic details (branch, year/semester, college type, admission quota such as KCET / COMEDK / Management / Lateral Entry / SNQ)
   - Domicile and residency (Karnataka domicile status, district, urban/rural, hosteller vs. day scholar)
   - Category and special status (GM, SC, ST, Category-1, 2A, 2B, 3A, 3B, minority, gender, PwD, Kalyana-Karnataka / Article 371J, defence)
   - Family financial profile (annual family income, parent occupation category, BPL/APL status, document readiness flags — *no raw IDs or certificate uploads stored in MVP*)
   - Academic performance and prior claims (10th/12th or diploma %, latest CGPA/SGPA, active backlogs, prior scholarship claimed)
3. **Scholarship Matches**
   View ranked, explainable results grouped into **Eligible**, **Likely / Needs Verification**, and **Not Eligible**:
   - Rule-by-rule breakdown of passed, failed, and missing criteria
   - Estimated benefit type/range, deadline window, and official portal link
   - Required document checklist (e.g., Caste/Income certificate RD readiness, Bonafide, Fee receipt, Study certificate, NPCI/Aadhaar seeding reminder)
   - Mutual-exclusivity and stacking notes (e.g., state vs. central schemes)

## Proposed Tech Stack

*(Planned — not yet scaffolded. Full rationale in [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md).)*

| Layer | Planned Choice |
| --- | --- |
| Frontend | React + Vite + TypeScript |
| Backend API | Node.js + Express + TypeScript |
| Database | PostgreSQL (via Prisma or Drizzle ORM) |
| Matching Engine | Deterministic JSON rule engine with three-valued logic (`PASS` / `FAIL` / `UNKNOWN`) |
| Auth | Email/password with Argon2id/bcrypt + HTTP-only JWT/refresh cookies |
| Validation | Shared Zod schemas |
| Testing | Vitest + Supertest + Playwright |

## Current Repository Structure

```text
StudentClaim/
├── .env.example          # Environment variable template
├── .gitignore            # Git ignore rules
├── README.md             # Project overview and setup guide
└── docs/
    └── ARCHITECTURE.md   # System architecture, schema, rule engine, and roadmap
```

See [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md#5-planned-repository-layout) for the proposed application directory layout once implementation begins.

## Environment Configuration

When application scaffolding begins:

1. Copy the environment template:
   - **PowerShell:** `Copy-Item .env.example .env`
   - **Bash:** `cp .env.example .env`
2. Update placeholder values in `.env` (PostgreSQL connection string, strong random `JWT_ACCESS_SECRET` / `JWT_REFRESH_SECRET`, and `CORS_ALLOWED_ORIGINS`).
3. Never commit `.env` to version control.

## Planned Scholarship Scope

StudentClaim is designed to catalogue and version eligibility rules by academic year across:

- **State schemes (SSP Karnataka / DTE):** Post-Matric scholarships for SC/ST, Backward Classes (Cat-1, 2A, 2B, 3A, 3B), Vidyasiri food & accommodation allowance, Minority Welfare schemes, Defence/Ex-Servicemen schemes, and Technical Education schemes.
- **Admission / quota fee relief:** Supernumerary Quota (SNQ) via KEA/KCET (flagged as institutional quota fee relief rather than direct payout).
- **Central / AICTE / NSP schemes:** AICTE Pragati, Saksham, Swanath, Central Sector Scheme of Scholarships (CSSS), and eligible national merit-cum-means schemes.
- **Private & CSR scholarships:** Engineering-focused corporate CSR and foundation scholarships open to Karnataka B.E./B.Tech students.

## Disclaimer

StudentClaim is an **informational discovery and eligibility-guidance portal**, not a government portal and not a scholarship-disbursing authority. Eligibility rules, income caps, benefit amounts, and deadlines change every academic year. Students must always verify final eligibility and submit applications directly through official portals (such as SSP Karnataka, NSP, AICTE, or the respective CSR portal).

## Key Design Principles

- **Explainable Matching:** Deterministic rules replace opaque guesswork; every match shows *why* it passed, failed, or needs verification.
- **Privacy by Default (DPDP-Aware):** Minimal PII collection in MVP — no raw Aadhaar numbers, bank account numbers, PAN, or uploaded certificate PDFs.
- **Data-Driven Versioning:** Scholarship rules are stored as structured records tagged with `academicYear`, `sourceUrl`, and `lastVerifiedAt`.

## Documentation

- [System Architecture & Design (`docs/ARCHITECTURE.md`)](./docs/ARCHITECTURE.md)
- [Environment Template (`.env.example`)](./.env.example)

## Roadmap

- Confirm open architectural decisions in [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md#13-open-decisions--assumptions).
- Scaffold backend API, database migrations, and deterministic rule engine with unit tests.
- Implement the 3-step frontend flow (Login/Register → Onboarding Wizard → Scholarship Matches).
- Curate and verify initial academic-year scholarship dataset from official notifications.

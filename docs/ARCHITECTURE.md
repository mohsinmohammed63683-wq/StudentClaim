# StudentClaim — Architecture & System Design

**Status:** Draft (Pre-Implementation)
**Last Updated:** 2026-12-30
**Scope:** Karnataka B.E. / B.Tech scholarship discovery and eligibility portal
**Primary Flow:** `Login / Register` → `Onboarding Wizard` → `Scholarship Matches`

> No frontend or backend application code has been created yet. This document defines the proposed architecture, data model, rule engine contract, API surface, security posture, and implementation roadmap.

---

## 1. Goals & Non-Goals

### Goals
- Guide Karnataka B.E./B.Tech students from account creation to explainable scholarship matches in **3 clear steps**.
- Provide **deterministic, auditable eligibility evaluation** with explicit pass/fail/missing-info reasons.
- Support incomplete student profiles gracefully via three-valued logic (`PASS`, `FAIL`, `UNKNOWN`) so potential scholarships are not silently hidden.
- Store scholarship rules as **versioned, academic-year data** with official source links and verification timestamps.
- Minimize personal data collection while preserving match accuracy.

### Non-Goals (MVP)
- Submitting applications directly to SSP Karnataka, NSP, AICTE, or CSR portals.
- Collecting or storing raw Aadhaar numbers, bank account details, PAN, or raw document PDFs/images.
- Live scraping of government portals during user requests.
- Guaranteeing final approval or exact payout amounts (official portals remain the source of truth).

---

## 2. System Context & High-Level Architecture

```mermaid
flowchart LR
    Student["Student (Web Browser)"] --> WebApp["Frontend SPA (React + Vite + TS)"]
    WebApp -->|"REST JSON / HTTPS + HTTP-only Cookies"| API["Backend API (Node.js + Express + TS)"]
    API --> Auth["Auth Module (Session / JWT)"]
    API --> Wizard["Profile & Onboarding Service"]
    API --> Engine["Deterministic Rule Engine"]
    API --> Admin["Curation / Seed CLI & Admin Endpoints"]
    Auth --> DB["PostgreSQL"]
    Wizard --> DB
    Engine --> DB
    Admin --> DB
    DB -.->|"Seeded / verified from"| Official["Official Sources (SSP, NSP, AICTE, DTE, CSR)"]
```

### Architectural Style
- **Modular Monolith** backend with cleanly separated domain modules (`auth`, `profile`, `scholarships`, `matching`, `curation`).
- Avoids premature microservices overhead while keeping the rule engine pure and independently testable.
- **Data-driven matching:** Rules live in PostgreSQL rather than hardcoded `if/else` trees, allowing academic-year updates without code deployments.

---

## 3. Core 3-Step User Flow

```mermaid
flowchart LR
    S1["Step 1: Login / Register"] -->|"Authenticated session"| S2["Step 2: Onboarding Wizard"]
    S2 -->|"Draft auto-save"| S2
    S2 -->|"Submit complete profile"| S3["Step 3: Scholarship Matches"]
    S3 -->|"Edit profile / re-evaluate"| S2
    S3 -->|"Open official portal"| Ext["External Portal (SSP / NSP / AICTE / CSR)"]
```

### Step 1 — Login / Register
- Supports email + password registration and login (optional Google OAuth deferred to post-MVP).
- Validates inputs server-side, hashes passwords with Argon2id (or bcrypt), issues short-lived access token + rotating refresh token via HTTP-only `SameSite=Lax` cookies.
- Redirect logic:
  - New user or incomplete profile → Step 2 (`Onboarding Wizard`).
  - Completed profile → Step 3 (`Scholarship Matches`), with an option to revisit/edit Step 2.

### Step 2 — Onboarding Wizard
Multi-section guided form with **draft persistence** after each section (students can leave and resume):

| Section | Key Fields | Why It Matters |
| --- | --- | --- |
| A. Academic Identity | Degree (`B.E.` / `B.Tech`), branch, current year/semester, university/college type (Govt / Aided / Private Unaided / Autonomous / VTU-affiliated), admission quota (KCET, COMEDK, Management, Lateral Entry, SNQ) | Filters degree-specific, quota-specific (e.g., SNQ), and college-type eligibility |
| B. Domicile & Residency | Karnataka domicile status, years studied in Karnataka, district/taluk, urban vs. rural, residence mode (hosteller / day scholar / PG) | Separates state vs. non-state eligibility; critical for Vidyasiri / hostel stipends |
| C. Social & Special Category | Category (`GM`, `SC`, `ST`, `Cat-1`, `2A`, `2B`, `3A`, `3B`), minority community, gender, PwD flag & %, Defence/Ex-servicemen, Kalyana-Karnataka (Art. 371J) | Maps directly to Karnataka Social/Backward/Minority Welfare and AICTE Pragati/Saksham/Swanath |
| D. Financial & Family | Annual family income (INR), parent occupation type, ration card type (`BPL` / `Antyodaya` / `APL` / `None`), RD-number income/caste certificate readiness flags | Drives income-ceiling rules and document readiness warnings |
| E. Performance & History | 10th %, 12th/Diploma %, latest CGPA/SGPA, active backlogs count, attendance band, previously claimed scheme categories | Supports merit thresholds, renewal eligibility, and mutual-exclusivity checks |

- Explicit **privacy consent** notice shown before saving sensitive category/income attributes.
- Conditional questions appear only when relevant (e.g., PwD percentage shown only if PwD is `true`).

### Step 3 — Scholarship Matches
- Evaluates the saved student profile against all active scholarships for the current `academicYear`.
- Groups results into three buckets:
  1. **Eligible** — All mandatory rules pass.
  2. **Likely / Needs Verification** — Zero rules fail, but one or more rules returned `UNKNOWN` (missing profile field or unconfirmed document readiness).
  3. **Not Eligible** — One or more mandatory rules failed (collapsed by default; expandable so students understand *why*).
- Each match card surfaces:
  - Name, awarding body, source category (`STATE_SSP`, `QUOTA_RELIEF`, `CENTRAL_NSP_AICTE`, `PRIVATE_CSR`)
  - Benefit summary & type (tuition reimbursement, maintenance stipend, hostel allowance, fee waiver)
  - Application window / deadline status (`OPEN`, `CLOSING_SOON`, `UPCOMING`, `CLOSED`)
  - **Eligibility breakdown**: matched criteria, failed criteria, and missing fields with a direct link back to the relevant wizard section
  - **Document checklist** with student readiness indicators (e.g., Caste/Income RD, Study Certificate, Bonafide, Fee Receipt, Hostel Certificate, Aadhaar-NPCI seeding reminder)
  - **Stacking / mutual-exclusivity note** (e.g., warning when two schemes cover the same tuition component)
  - Direct link to the official portal + `lastVerifiedAt` timestamp
- Supports filtering (category, source, status, open deadlines) and bookmarking (`saved_scholarships`).

---

## 4. Proposed Technology Stack

| Layer | Proposed Choice | Rationale |
| --- | --- | --- |
| Frontend | React + Vite + TypeScript | Fast dev/build loop, strong typing for wizard state and match breakdowns |
| Styling / UI | Tailwind CSS + accessible primitives (e.g., Radix UI) | Rapid, responsive mobile-first UX (many students access on mobile) |
| Server State / Forms | TanStack Query + React Hook Form + Zod | Clean API caching, draft auto-save, and shared schema validation |
| Backend Runtime | Node.js (LTS) + Express + TypeScript | Single-language full stack sharing DTOs and Zod validation |
| Database | PostgreSQL | Relational integrity for user/profile/match data + `jsonb` for versioned rule trees |
| ORM / Migrations | Prisma (or Drizzle ORM) | Type-safe queries and reproducible schema migrations |
| Rule Engine | Custom pure TypeScript module | Zero external lock-in, deterministic, fast, easy to unit-test exhaustively |
| Auth | Argon2id (or bcrypt) + JWT access/refresh in HTTP-only cookies | Standard, secure session flow without localStorage token exposure |
| Testing | Vitest (unit), Supertest (API integration), Playwright (E2E) | Covers rule engine edge cases, API contracts, and the 3-step flow |
| Observability | Pino structured logging + `/health` & `/ready` endpoints | Lightweight, PII-safe production diagnostics |

---

## 5. Planned Repository Layout

*(Planned structure — none of these code directories exist yet.)*

```text
StudentClaim/
├── .env.example
├── .gitignore
├── README.md
├── docs/
│   └── ARCHITECTURE.md
├── frontend/                     # Planned: React + Vite + TypeScript SPA
│   └── src/
│       ├── app/                  # Router, providers, layouts
│       ├── features/
│       │   ├── auth/             # Step 1: Login / Register
│       │   ├── onboarding/       # Step 2: Multi-section Wizard
│       │   └── matches/          # Step 3: Scholarship Matches & Breakdown
│       ├── components/           # Shared UI components
│       ├── lib/                  # API client, Zod schemas, formatters
│       └── styles/
└── backend/                      # Planned: Node.js + Express + TypeScript API
    ├── prisma/                   # Schema, migrations, versioned seed scripts
    └── src/
        ├── config/               # Env parsing & validation
        ├── modules/
        │   ├── auth/             # Registration, login, refresh, logout
        │   ├── profile/          # Onboarding draft & submission
        │   ├── scholarships/     # Catalog, filters, bookmarks
        │   ├── matching/         # Pure rule engine + evaluation orchestrator
        │   └── curation/         # Admin/CLI import & verification tools
        ├── middleware/           # Auth guard, error handler, rate limiter
        ├── lib/                  # Logger, crypto, DB client
        └── server.ts
```

*Note:* If preferred during implementation, `frontend/` and `backend/` can share a `packages/shared/` workspace for Zod schemas and match-response types.

---

## 6. Data Model & Database Schema

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : holds
    USERS ||--o| STUDENT_PROFILES : owns
    USERS ||--o{ SCHOLARSHIP_MATCHES : receives
    USERS ||--o{ SAVED_SCHOLARSHIPS : bookmarks
    SCHOLARSHIPS ||--o{ SCHOLARSHIP_RULES : defines
    SCHOLARSHIPS ||--o{ SCHOLARSHIP_DOCUMENTS : requires
    SCHOLARSHIPS ||--o{ SCHOLARSHIP_MATCHES : evaluated_for
    SCHOLARSHIPS ||--o{ SAVED_SCHOLARSHIPS : saved_in
    SCHOLARSHIPS ||--o{ SCHOLARSHIP_EXCLUSIONS : conflicts_with

    USERS {
        uuid id PK
        string email UK
        string password_hash
        string role
        boolean email_verified
        timestamptz consent_accepted_at
        timestamptz created_at
        timestamptz updated_at
    }

    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        string token_hash UK
        timestamptz expires_at
        timestamptz revoked_at
        timestamptz created_at
    }

    STUDENT_PROFILES {
        uuid id PK
        uuid user_id FK
        string full_name
        string degree_type
        string branch
        int current_semester
        string college_type
        string admission_quota
        boolean is_karnataka_domicile
        int karnataka_study_years
        string district
        string residency_type
        string residence_mode
        string social_category
        string minority_community
        string gender
        boolean is_pwd
        int pwd_percentage
        boolean is_defence_ward
        boolean is_hk_region
        int annual_family_income_inr
        string parent_occupation
        string ration_card_type
        boolean has_income_cert_rd
        boolean has_caste_cert_rd
        decimal tenth_percent
        decimal twelfth_or_diploma_percent
        decimal current_cgpa
        int active_backlogs
        string attendance_band
        jsonb prior_scholarship_codes
        boolean is_complete
        int wizard_step_completed
        int profile_version
        timestamptz updated_at
    }

    SCHOLARSHIPS {
        uuid id PK
        string code UK
        string academic_year
        string name
        string provider_name
        string source_type
        string benefit_type
        string benefit_summary
        int estimated_amount_min_inr
        int estimated_amount_max_inr
        date application_open_date
        date application_close_date
        string official_portal_url
        string status
        timestamptz last_verified_at
        string source_citation
        timestamptz updated_at
    }

    SCHOLARSHIP_RULES {
        uuid id PK
        uuid scholarship_id FK
        int version
        jsonb rule_tree
        string notes
        boolean is_active
        timestamptz created_at
    }

    SCHOLARSHIP_DOCUMENTS {
        uuid id PK
        uuid scholarship_id FK
        string document_code
        string label
        boolean is_mandatory
        string readiness_profile_field
        string notes
    }

    SCHOLARSHIP_EXCLUSIONS {
        uuid id PK
        uuid scholarship_id FK
        uuid conflicting_scholarship_id FK
        string reason
    }

    SCHOLARSHIP_MATCHES {
        uuid id PK
        uuid user_id FK
        uuid scholarship_id FK
        int profile_version
        int rule_version
        string match_status
        int rank_score
        jsonb explanation
        timestamptz evaluated_at
    }

    SAVED_SCHOLARSHIPS {
        uuid id PK
        uuid user_id FK
        uuid scholarship_id FK
        string tracking_state
        timestamptz saved_at
    }
```

### Schema Notes
- `SCHOLARSHIPS.code` combined with `academic_year` (or versioned rows via `code` convention) allows keeping historical academic-year records for auditing and renewals.
- `STUDENT_PROFILES.profile_version` increments on profile changes so cached `SCHOLARSHIP_MATCHES` can be reliably invalidated or re-evaluated.
- `SCHOLARSHIP_DOCUMENTS.readiness_profile_field` optionally maps a document (e.g., Income Certificate) to a boolean flag on `STUDENT_PROFILES` (`has_income_cert_rd`) to highlight readiness gaps without storing files.

---

## 7. Deterministic Eligibility Rule Engine

### Why Deterministic Rules?
- Government and CSR eligibility criteria are explicit predicates (category, income ceiling, domicile, quota, gender, PwD, academic thresholds).
- Deterministic evaluation guarantees **reproducibility**, **zero hallucination**, **instant latency (<10 ms per student locally)**, and **clear human-readable explanations**.

### Rule DSL (Illustrative Example)
> *Note: The JSON below illustrates the rule DSL format only. Actual income limits, categories, and marks thresholds must be verified against official notifications before seeding production data.*

```json
{
  "op": "all",
  "rules": [
    {
      "id": "domicile_ka",
      "field": "is_karnataka_domicile",
      "operator": "eq",
      "value": true,
      "label": "Must be a Karnataka domicile student"
    },
    {
      "id": "eligible_categories",
      "field": "social_category",
      "operator": "in",
      "value": ["CAT_1", "2A", "2B", "3A", "3B"],
      "label": "Open to specified Karnataka backward class categories"
    },
    {
      "id": "income_cap",
      "field": "annual_family_income_inr",
      "operator": "lte",
      "value": 250000,
      "label": "Annual family income within scheme limit"
    },
    {
      "id": "hostel_or_distance",
      "op": "any",
      "rules": [
        {
          "field": "residence_mode",
          "operator": "eq",
          "value": "HOSTELLER",
          "label": "Residing in a recognized hostel"
        },
        {
          "field": "is_hk_region",
          "operator": "eq",
          "value": true,
          "label": "Qualifying regional exemption (if applicable)"
        }
      ]
    }
  ]
}
```

### Supported Operators
- **Boolean combinators:** `all` (AND), `any` (OR), `not` (NOT)
- **Leaf comparisons:** `eq`, `neq`, `in`, `not_in`, `lte`, `gte`, `between`, `contains_any`, `is_true`, `is_false`

### Three-Valued Evaluation Logic
Every leaf predicate evaluates to one of:
- `PASS` — Student value is present and satisfies the rule.
- `FAIL` — Student value is present and violates the rule.
- `UNKNOWN` — Required profile field is `null`/unanswered.

Combinator truth tables:
- `all`: any `FAIL` → `FAIL`; else any `UNKNOWN` → `UNKNOWN`; else `PASS`.
- `any`: any `PASS` → `PASS`; else any `UNKNOWN` → `UNKNOWN`; else `FAIL`.
- `not`: `PASS` ↔ `FAIL`; `UNKNOWN` → `UNKNOWN`.

Rollup to scholarship match bucket:
- Root `PASS` → `ELIGIBLE`
- Root `UNKNOWN` → `LIKELY_NEEDS_VERIFICATION`
- Root `FAIL` → `NOT_ELIGIBLE`

### Explainability Output Contract
Each evaluated match produces a structured `explanation` payload:

```json
{
  "status": "LIKELY_NEEDS_VERIFICATION",
  "passedRules": [
    { "id": "domicile_ka", "label": "Must be a Karnataka domicile student" }
  ],
  "failedRules": [],
  "missingFields": [
    {
      "id": "income_cap",
      "field": "annual_family_income_inr",
      "wizardSection": "D",
      "label": "Annual family income within scheme limit"
    }
  ],
  "documentReadiness": [
    { "documentCode": "INCOME_CERT_RD", "label": "Valid Income Certificate (RD)", "ready": false }
  ],
  "exclusionWarnings": [
    {
      "conflictingScholarshipCode": "EXAMPLE_CENTRAL_SCHEME",
      "reason": "May not be combined with another tuition-fee reimbursement scheme."
    }
  ]
}
```

### Ranking Strategy
Within each match bucket, results are ordered deterministically:
1. **Application status:** `OPEN` / `CLOSING_SOON` before `UPCOMING`; `CLOSED` last.
2. **Deadline urgency:** Soonest upcoming close date first for open schemes.
3. **Estimated benefit:** Higher midpoint `estimated_amount_*_inr` as tie-breaker.
4. **Source clarity:** Verified official entries with newer `last_verified_at` win ties.

---

## 8. API Design (`/api/v1`)

| Group | Method | Endpoint | Purpose | Auth |
| --- | --- | --- | --- | --- |
| Health | `GET` | `/health` | Liveness check | Public |
| Health | `GET` | `/ready` | DB readiness check | Public |
| Auth | `POST` | `/auth/register` | Create student account & start session | Public |
| Auth | `POST` | `/auth/login` | Sign in with email/password | Public |
| Auth | `POST` | `/auth/refresh` | Rotate refresh token cookie | Cookie |
| Auth | `POST` | `/auth/logout` | Revoke refresh token & clear cookies | User |
| Auth | `GET` | `/auth/me` | Current user + onboarding completion flag | User |
| Profile | `GET` | `/profile` | Fetch saved draft or completed profile | User |
| Profile | `PATCH` | `/profile/draft` | Save partial wizard section progress | User |
| Profile | `PUT` | `/profile` | Validate & submit full onboarding profile; trigger matching | User |
| Profile | `DELETE` | `/profile` / `/account` | Delete profile or entire user account (DPDP erasure) | User |
| Matches | `GET` | `/matches` | List grouped scholarship matches (supports status/source/open filters) | User |
| Matches | `POST` | `/matches/recompute` | Re-run matching against latest rules | User |
| Matches | `GET` | `/matches/:scholarshipId` | Detailed rule breakdown, documents, exclusions | User |
| Scholarships | `GET` | `/scholarships` | Browse public catalogue metadata | Public |
| Scholarships | `POST` | `/saved/:scholarshipId` | Bookmark / update tracking state (`SAVED`, `IN_PROGRESS`, `APPLIED`) | User |
| Scholarships | `DELETE` | `/saved/:scholarshipId` | Remove bookmark | User |
| Curation | `POST` | `/admin/scholarships` | Create or version a scholarship record + rule tree | Admin |
| Curation | `PATCH` | `/admin/scholarships/:id` | Update deadlines, verification date, or active status | Admin |

### Standard Error Envelope
```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "One or more onboarding fields are invalid.",
    "details": [{ "field": "annual_family_income_inr", "issue": "Must be a non-negative integer" }],
    "requestId": "req_01J..."
  }
}
```

---

## 9. Security, Privacy & Compliance

- **Authentication & Sessions:**
  - Passwords hashed with Argon2id (preferred) or bcrypt (configurable cost factor).
  - Access tokens short-lived (`15m`); refresh tokens hashed at rest in `refresh_tokens` and rotated on every refresh.
  - Tokens stored exclusively in `HttpOnly`, `SameSite=Lax`, `Secure` (production) cookies — never `localStorage`.
- **Web Hardening:**
  - Strict CORS allowlist (`CORS_ALLOWED_ORIGINS`), Helmet security headers, request body size limits, Zod schema validation on all inputs.
  - Rate limiting on `/auth/*` endpoints to mitigate brute-force and credential stuffing.
  - Parameterized queries via ORM (no raw SQL string concatenation).
- **Minimal PII & DPDP Act 2023 Awareness:**
  - Explicitly collect user consent (`consent_accepted_at`) before storing demographic/income profile fields.
  - **Do not store** Aadhaar numbers, bank account numbers, IFSC, PAN, or uploaded identity/income PDFs in MVP.
  - Provide self-service account & data deletion endpoint.
  - Never log emails, passwords, income values, or social categories in application logs.

---

## 10. Data Governance & Scheme Lifecycle

1. **Authoritative Source Requirement:** Every active scholarship record must specify `source_citation`, `official_portal_url`, `academic_year`, and `last_verified_at`.
2. **Annual Rollover:** When a new academic year begins (e.g., `2026-27` → `2027-28`), schemes are cloned and re-verified with updated dates/income caps rather than destructively overwriting historical entries.
3. **Rule Validation Before Activation:** Admin/CLI imports validate rule trees against a strict JSON schema and known `STUDENT_PROFILES` field whitelist before setting `is_active = true`.
4. **Mutual Exclusivity:** Schemes that disallow double-claiming are linked via `SCHOLARSHIP_EXCLUSIONS` so the UI always warns students before they apply.
5. **Stale-Data Flagging:** UI displays a visible notice if `last_verified_at` is older than a configurable threshold (e.g., 180 days).

---

## 11. Testing & Observability Strategy

- **Rule Engine Unit Tests (Highest Priority):**
  - Matrix tests covering every operator, nested `all`/`any`/`not` combinations, boundary values (income exactly equal to cap vs. `cap + 1`), and missing-field `UNKNOWN` propagation.
  - Regression fixture suite matching representative Karnataka student personas against seeded rule sets.
- **API Integration Tests:**
  - Auth lifecycle (register, duplicate email, login, refresh rotation, logout revocation, unauthorized access).
  - Partial wizard draft saves, full submission validation, match re-computation, and account deletion.
- **End-to-End Tests (Playwright):**
  - Complete 3-step journey: Register → complete Onboarding Wizard → inspect Eligible / Needs Verification / Not Eligible buckets → edit profile → confirm match updates.
- **Observability:**
  - Request correlation IDs (`requestId`), structured JSON logs (redacted PII), `/health` and `/ready` probes.

---

## 12. Phased Implementation Roadmap

1. **Phase 1 — Foundation & Rule Engine**
   - Scaffold `backend/` and `frontend/` workspaces, configure linting/formatting/test runner.
   - Define database migrations and build the pure TypeScript rule engine + unit test matrix.
2. **Phase 2 — Core 3-Step MVP**
   - Implement Auth (Step 1), Onboarding Wizard with draft persistence (Step 2), and Scholarship Matches with explainability & filters (Step 3).
   - Seed an initial verified set of Karnataka B.E./B.Tech scholarships (SSP, DTE/SNQ note, AICTE/NSP, select CSR schemes).
3. **Phase 3 — Hardening & Curation**
   - Add Playwright E2E coverage, accessibility audit (keyboard/mobile/contrast), stale-data indicators, and CLI/admin import tooling.
4. **Phase 4 — Post-MVP Enhancements**
   - Optional Google OAuth, email deadline reminders, Kannada/English bilingual UI, and personal application checklist tracker.

---

## 13. Open Decisions & Assumptions

| Decision | Current Proposal | Alternatives / Notes |
| --- | --- | --- |
| ORM | Prisma | Drizzle ORM (lighter runtime, SQL-first) |
| Monorepo layout | `frontend/` + `backend/` folders | Turborepo/pnpm workspaces with `packages/shared/` |
| Password hashing | Argon2id | bcrypt (easier zero-native-addon fallback on some hosts) |
| Admin curation UI | CLI seed scripts + protected admin API first | Dedicated web admin dashboard in Phase 3+ |
| Localization | English first | English + Kannada (`i18next`) in Phase 4 |
| Hosting | Any container/Node host + managed PostgreSQL | Render / Railway / Fly.io + Neon / Supabase Postgres |

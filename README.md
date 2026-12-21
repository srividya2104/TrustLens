# TrustLens — AI-Powered Fake News & Content Verification Platform

TrustLens is a full-stack web application that helps users evaluate whether online news articles, URLs, and viral text claims are supported by real evidence. Instead of blindly trusting an AI-generated answer, TrustLens extracts factual claims, retrieves external evidence from multiple independent APIs, compares supporting and contradicting sources, calculates a transparent credibility score (0–100), and produces a downloadable PDF verification report.

---

## Problem Statement

Misinformation, misleading headlines, and unverified claims spread rapidly across social media and news platforms. Everyday readers often lack the time or tools to cross-check claims against independent reporting and existing fact-checks.

---

## Key Features

- **User Authentication & Security**: Registration, login, logout, BCrypt password hashing, stateless JWT authentication (`sessionStorage` on frontend), user-isolated data access, and SSRF protection for URLs.
- **Article & Text Verification**: Submit either a news article URL (extracted via Tavily Extract) or raw article/claim text.
- **AI Claim Extraction (Gemini API)**: Separates verifiable factual claims from opinions and predictions in structured JSON.
- **Multi-Source Evidence Collection**:
  - **Tavily Search API** – web search for supporting/contradicting context.
  - **Google Fact Check Tools API** – existing published fact-check reviews.
  - **NewsAPI** – related coverage from independent news publishers.
- **Anti-Hallucination Grounding**: Gemini compares claims **only** against actually retrieved evidence; any unretrieved URL cited by the AI is stripped out on the backend.
- **Transparent Credibility Score (0–100)**: Deterministic backend scoring formula based on unique domain coverage, supporting/contradicting evidence, fact-check ratings, and claim consistency.
- **Five Calibrated Verdicts**: `VERIFIED`, `MOSTLY_TRUE`, `MISLEADING`, `FALSE`, `UNVERIFIED`.
- **Dashboard & Analytics**: User-specific verdict counters, distribution bars, and recent verification activity.
- **Verification History**: Search by title, filter by verdict, sort by date, Spring Data JPA pagination, view past reports, and delete records.
- **PDF Report Download**: Formatted, paginated PDF reports built with Apache PDFBox 3.x including clickable source URLs and limitations disclosures.
- **User Profile**: View account creation date, total verifications, and update display name.

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Spring Security, Bean Validation, JJWT 0.12.6, BCrypt, Apache PDFBox 3.0.3, Maven |
| **Frontend** | React 18, Vite 5, React Router 6, Tailwind CSS 3, Axios, Lucide React |
| **Database** | MySQL (`trustlens`) |
| **External APIs** | Google Gemini API, Tavily Search & Extract API, Google Fact Check Tools API, NewsAPI |
| **Testing** | JUnit 5, Mockito, Postman |

---

## Architecture Diagram

```text
React Frontend (Vite + Tailwind, port 5173)
        │  REST APIs (JSON + Bearer JWT via Axios)
        ▼
Spring Boot Backend (port 8080)
  Security Filter (JWT)
        ▼
  Controller Layer  ──►  Service Layer  ──►  Repository Layer (JPA)
                              │                       │
                              ▼                       ▼
                    Integration Clients          MySQL Database
             (Gemini, Tavily, Fact Check,         (users,
                      NewsAPI)                verification_history,
                                             verification_evidence)
```

> External API keys live **only** in backend environment variables and are never exposed in React code.

---

## Folder Structure

```text
TrustLens/
├── .env.example
├── README.md
├── TrustLens.postman_collection.json
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/trustlens/
│       │   │   ├── TrustLensApplication.java
│       │   │   ├── config/        (AppConfig, SecurityConfig)
│       │   │   ├── controller/    (Auth, Verification, Dashboard, User, Health)
│       │   │   ├── dto/           (Request/Response DTOs)
│       │   │   ├── entity/        (User, VerificationHistory, VerificationEvidence, Verdict, EvidenceType)
│       │   │   ├── exception/     (Custom exceptions + GlobalExceptionHandler)
│       │   │   ├── integration/   (UrlValidator, TavilyClient, GoogleFactCheckClient, NewsApiClient, GeminiClient)
│       │   │   ├── repository/    (UserRepository, VerificationHistoryRepository, VerificationEvidenceRepository)
│       │   │   ├── security/      (JwtUtil, JwtAuthenticationFilter, CustomUserDetailsService)
│       │   │   └── service/       (AuthService, UserService, CredibilityScoreService, VerificationService, HistoryService, PdfReportService)
│       │   └── resources/
│       │       └── application.properties
│       └── test/java/com/trustlens/
│           ├── integration/GeminiClientTest.java
│           ├── security/JwtUtilTest.java
│           └── service/ (AuthServiceTest, CredibilityScoreServiceTest, VerificationServiceTest, HistoryServiceTest)
└── frontend/
    ├── package.json
    ├── .env.example
    └── src/
        ├── api/api.js
        ├── context/AuthContext.jsx
        ├── components/ (AppLayout, ProtectedRoute, VerdictBadge, ScoreGauge, Toast, ConfirmModal, LoadingSpinner)
        ├── pages/      (LandingPage, RegisterPage, LoginPage, DashboardPage, VerifyPage, ResultsPage, HistoryPage, ProfilePage)
        ├── App.jsx
        └── main.jsx
```

---

## Database Setup (MySQL)

1. Open **MySQL Workbench** (or CLI) and create the database:
   ```sql
   CREATE DATABASE IF NOT EXISTS trustlens;
   ```
2. Spring Data JPA (`ddl-auto=update`) automatically creates the three tables on startup:
   - **`users`**: `id`, `name`, `email` (unique indexed), `password` (BCrypt hash), `created_at`
   - **`verification_history`**: `id`, `user_id` (FK -> `users.id`), `article_title`, `submitted_url`, `submitted_text`, `publisher`, `publication_date`, `verdict`, `credibility_score`, `summary`, `score_explanation`, `claims_json`, `limitations`, `created_at`
   - **`verification_evidence`**: `id`, `verification_id` (FK -> `verification_history.id`), `source_name`, `source_url`, `source_title`, `publication_date`, `evidence_type`, `relevance`, `description`

---

## Environment Variable Configuration

Set these variables in your PowerShell session (or IDE run configuration) before starting Spring Boot. See [.env.example](.env.example).

| Variable | Purpose | Required? |
| --- | --- | --- |
| `DB_USERNAME` | MySQL username (defaults to `root`) | Yes |
| `DB_PASSWORD` | MySQL password (defaults to `root`) | Yes |
| `JWT_SECRET` | Random secret key (**minimum 32 characters**) | Yes for production |
| `GEMINI_API_KEY` | Google Gemini API key (claim extraction & evidence comparison) | Optional for dev boot; needed for AI analysis |
| `GEMINI_MODEL` | Gemini model name (defaults to `gemini-2.0-flash`) | Optional |
| `TAVILY_API_KEY` | Tavily API key (URL extraction & web search) | Optional for dev boot; needed for URL extraction & web search |
| `GOOGLE_FACT_CHECK_API_KEY` | Google Fact Check Tools API key | Optional |
| `NEWS_API_KEY` | NewsAPI key (publisher cross-check) | Optional |

### Where to Get External API Keys
- **Google Gemini API**: Google AI Studio (`https://aistudio.google.com/apikey`)
- **Tavily Search & Extract API**: Tavily Dashboard (`https://app.tavily.com`)
- **Google Fact Check Tools API**: Google Cloud Console → Enable *Fact Check Tools API* → Create API Key
- **NewsAPI**: NewsAPI Dashboard (`https://newsapi.org/register`)

> The backend starts cleanly even without external API keys. When a key is missing or an API fails, TrustLens discloses the exact limitation and returns `UNVERIFIED` instead of inventing evidence.

---

## How to Run Locally

### 1. Run Backend (PowerShell)
```powershell
cd backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace_with_a_strong_random_secret_at_least_32_characters"
$env:GEMINI_API_KEY="your_gemini_key"
$env:TAVILY_API_KEY="your_tavily_key"
$env:GOOGLE_FACT_CHECK_API_KEY="your_factcheck_key"
$env:NEWS_API_KEY="your_newsapi_key"
mvn spring-boot:run
```
Health check: `http://localhost:8080/api/health`

### 2. Run Frontend (PowerShell)
```powershell
cd frontend
npm install
npm run dev
```
Open: `http://localhost:5173`

---

## Authentication Flow & Storage Trade-Off

1. User registers (`POST /api/auth/register`) or logs in (`POST /api/auth/login`).
2. Backend validates credentials using **BCrypt** and returns a signed **JWT** (default expiry: 24 hours).
3. Frontend stores the JWT in **`sessionStorage`** (automatically cleared when the browser tab closes) and attaches `Authorization: Bearer <token>` on every API call.
4. `JwtAuthenticationFilter` validates the signature and expiry on every protected request.

**Security Trade-Off (`sessionStorage` vs. `HttpOnly` Cookies):**
- `sessionStorage` is simpler for a student REST + Vite dev setup across ports (`5173` → `8080`) and avoids CSRF cookie configuration, and clears automatically when the tab closes. However, any JavaScript running via an XSS vulnerability could read it.
- In a hardened production deployment, **`HttpOnly; Secure; SameSite=Strict` cookies** protect the JWT from XSS scripts, paired with CSRF tokens.

---

## Verification Workflow

1. **Input & SSRF Validation**: If a URL is submitted, `UrlValidator` enforces `http`/`https`, resolves DNS, and blocks `localhost`, private IPs (`10.x`, `172.16-31.x`, `192.168.x`), loopback, and cloud metadata (`169.254.x`).
2. **Article Extraction**: `TavilyClient.extractArticle` retrieves readable content and metadata. If extraction fails, an honest error asks the user to paste the text directly.
3. **Claim Extraction**: `GeminiClient.extractClaims` returns structured JSON separating factual claims from opinions.
4. **Evidence Collection**: Up to 3 top verifiable claims are searched across Tavily, Google Fact Check Tools, and NewsAPI. Results are deduplicated by URL.
5. **Grounded AI Comparison**: `GeminiClient.analyzeEvidence` compares claims strictly against retrieved sources. Any URL not present in retrieved results is removed.
6. **Transparent Scoring (`CredibilityScoreService`)**:
   - Baseline: `50`
   - Unique domain coverage: `+2` to `+10`
   - Independent supporting domains: `+8` each (max `+25`)
   - Independent contradicting domains: `-14` each (max `-40`)
   - Fact-check ratings: positive (`+12`, max `+18`), mixed (`-8`, max `-16`), negative (`-18`, max `-35`)
   - Claim alignment: light adjustment (`+3` supported, `-5` contradicted, `-2` mixed)
   - Score bands: `0–30` Low credibility, `31–60` Needs verification, `61–100` Higher credibility
   - Insufficient evidence (`< 2` unique domains and `0` fact-checks) forces **`UNVERIFIED`** and caps the score at `55`.
7. **Persistence & PDF**: Report + evidence rows are saved in MySQL under the user's ID and can be downloaded as a formatted PDF at any time.

> **Important**: Credibility scores are indicative assessments based strictly on retrieved sources — not scientifically proven probabilities.

---

## REST API Reference

| Method | Endpoint | Auth | Description |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Backend health check |
| `POST` | `/api/auth/register` | Public | Register a new account |
| `POST` | `/api/auth/login` | Public | Login and receive JWT |
| `POST` | `/api/verification/analyze` | JWT | Verify an article URL or text |
| `GET` | `/api/verification/{id}` | JWT | Get a single report (owner only) |
| `GET` | `/api/verification/history` | JWT | Paginated history (`page`, `size`, `search`, `verdict`, `sort`) |
| `GET` | `/api/verification/history/{id}` | JWT | Alias for single report (owner only) |
| `DELETE` | `/api/verification/{id}` | JWT | Delete a report (owner only) |
| `GET` | `/api/verification/{id}/report` | JWT | Download PDF report |
| `GET` | `/api/dashboard/stats` | JWT | User verdict stats & 5 recent reports |
| `GET` | `/api/user/profile` | JWT | View user profile & total count |
| `PUT` | `/api/user/profile` | JWT | Update user display name |

---

## Testing

### Unit Tests (Backend)
Run manually inside `backend/`:
```powershell
mvn test
```
Included tests: `AuthServiceTest`, `JwtUtilTest`, `CredibilityScoreServiceTest`, `GeminiClientTest`, `VerificationServiceTest`, `HistoryServiceTest`.

### Postman Testing
Import [TrustLens.postman_collection.json](TrustLens.postman_collection.json) into Postman:
1. Run **Register** or **Login** — a test script automatically stores the returned JWT in `{{token}}`.
2. Call **Dashboard Stats**, **Analyze Text**, **Get History**, **Download PDF**, and **Get Profile**.

---

## Screenshots

*(Add screenshots of your running Landing Page, Dashboard, Verify Page, Results Page, History Page, and PDF Report here before your hackathon demo.)*

---

## Known Limitations & Future Enhancements

**Current Limitations**
- Verification quality depends on configured external API keys and free-tier rate limits.
- Paywalled or bot-blocked news websites cannot be extracted automatically.
- NewsAPI developer tier primarily returns English articles from recent weeks.
- Credibility scoring is heuristic and requires human judgment for nuanced claims.

**Future Enhancements**
- Refresh tokens & `HttpOnly` cookie session hardening.
- Email verification workflow for changing email addresses.
- Multi-language news verification support.
- Browser extension for one-click article checks.
- Scheduled re-verification alerts when breaking stories update.

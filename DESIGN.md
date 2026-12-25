# DESIGN.md — EduQuiz AI (Swiss Editorial: Ấn phẩm & Khảo thí Học thuật)

## 1. Visual Identity & Design Read
- **Reading this as:** University examination & question-bank platform for lecturers, students, and academic admins, in a **Swiss Editorial / Academic Print** visual language, dial **ENERGY 2 / RHYTHM 3 / MOTION 1**.
- **Core Idea:** Replace dark SaaS banners, sparkle badges, and repetitive rounded-card grids with warm examination-paper surfaces (`#F5F2EB` / `#FFFFFF`), crisp ink typography (`#121417`), architectural `1px` rules, and a single high-contrast Vermilion seal accent (`#B93822`).
- **Anti-Slop Locks:** No blue-purple/glow gradients, no glassmorphism, no decorative `bi-stars` / "AI Powered" pills, no em dashes (`—`) in UI copy, no fabricated statistics, no repetitive 4-KPI + 3-card dashboard templates.

## 2. Verified Color Tokens (WCAG AA Checked)
| Token | Value | Contrast / Role |
| :--- | :--- | :--- |
| `--paper-bg` / `--bg-app` | `#F5F2EB` | Warm archival paper canvas & left navigation rail |
| `--paper-surface` / `--bg-surface` | `#FFFFFF` | Exam sheet, tables, form cards, preview cards |
| `--paper-subtle` / `--bg-subtle` | `#EDE8DE` | Hover states, table headers, quiet secondary surfaces |
| `--ink-primary` / `--text-primary` | `#121417` | Headings, body text, architectural `1px` structural rules (`16.50:1` on `#F5F2EB`, `18.45:1` on `#FFFFFF`) |
| `--ink-secondary` / `--text-secondary` | `#2E3238` | Labels & secondary copy |
| `--ink-muted` / `--text-muted` | `#57534E` | Captions & metadata (`6.82:1` on `#F5F2EB`, `7.63:1` on `#FFFFFF`) |
| `--border-color` | `#D6CFC2` | Hairline borders (`1px solid`) |
| `--border-ink` | `#121417` | Structural section dividers & editorial framing |
| `--accent-vermilion` / `--accent-coral` | `#B93822` | Single deliberate accent — primary CTAs, Submit button, active mark (`5.75:1` with `#FFFFFF`, `5.14:1` on `#F5F2EB`) |
| `--accent-vermilion-hover` | `#992B18` | Hover/active state for primary CTAs |
| `--accent-cobalt` / `--accent-primary` | `#1E3A8A` | Fountain-pen Cobalt — selected answer states, active nav links, secondary actions (`9.26:1` on `#F5F2EB`, `10.36:1` on `#FFFFFF`) |
| `--status-success` | `#166534` | Passed / correct status (`7.13:1` on `#FFFFFF`) |
| `--status-warning` | `#92400E` | Warning / flagged states |
| `--status-danger` | `#991B1B` | Errors & failed validation |

## 3. Typography
- **Display & Editorial Headings (`h1`, `h2`, `.editorial-display`):** `'Newsreader', Georgia, serif` (Vietnamese-complete high-contrast academic serif).
- **UI Body, Controls, Tables:** `'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, sans-serif`.
- **Numeric Indices, Question Numbers, Timers, Scores:** `'JetBrains Mono', ui-monospace, monospace` (`font-variant-numeric: tabular-nums`) — used strictly for real academic numbers (`01`, `44:59`, `8.50`), never as decorative headings.

## 4. Layout & Surface Rules
- **Landing (`index.html`):** Asymmetric editorial spread on warm paper (`#F5F2EB`) — left column typographic statement + primary CTA; right column **interactive sample quiz card** (working A/B/C/D selection + instant check & explanation) instead of static `01-04` feature boxes. Role directory rendered as a 3-column index separated by `1px` vertical rules.
- **Auth (`login.html`):** Two-column dossier sheet (left `#121417` ink panel with `#F5F2EB` type; right login form + crisp 1-click demo role selector).
- **App Shell (`fragments/layout.html`):** Hairline `1px` paper topbar + warm-paper left rail with geometric active bar; mobile drawer toggle with `aria-expanded` & Escape close; zero `bi-stars` AI icons in nav.
- **Role-Specific Dashboards:**
  - *Student:* Lead immediately with **Kỳ thi đang mở (Exam Ticket rows)** + compact recent attempts column; single inline metrics strip instead of 4 floating KPI cards.
  - *Teacher:* Lead with **Bàn tác nghiệp khảo thí** (direct actions for Tạo đề, Số hóa PDF, Ngân hàng câu hỏi) + **Đề thi gần đây** table, plus a hairline horizontal summary strip.
  - *Admin:* Lead with **System & AI Readiness + Chart analytics** (kept Chart.js data visualizations) + compact role actions index.
- **Exam Room (`student/exams/take.html`):** Clean white exam sheet + right-hand OMR answer grid (`q-nav-btn`), high-contrast `#1E3A8A` selected state, `#B93822` flagged & submit accent, no pulsing loop animations unless reduced-motion safe, strictly excludes `#aiFloatingWidget`.

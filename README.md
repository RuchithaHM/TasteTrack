# TasteTrack — Verified Hostel Food Feedback and Discussion System

TasteTrack is a single-computer Java Swing desktop prototype built for college hostel food accountability. Only students verified in person by their assigned hostel administrator against an official resident register may submit meal ratings, comment on posts, or support shared concerns.

## Important Prototype Scope & Limitations
- **Single-Computer Local Storage**: All records are persisted locally under `tastetrack-data/` (or `--data-dir=<path>`) using UTF-8 length-prefixed binary records (`LengthPrefixedCodec`) and atomic temp-file replacement (`AtomicFileStore`).
- **Not a Multi-User Server**: Separate installations on different computers do **not** share data or update in real time. A `FileLock` (`tastetrack.lock`) prevents multiple running instances on the same machine from corrupting shared files.
- **Data Protection**: Passwords are hashed using salted `PBKDF2WithHmacSHA256` (16-byte `SecureRandom` salt, 65,536 iterations). Local `.dat` data files are **not encrypted** at rest—this is intentionally documented for transparency.
- **Privacy Guarantee vs. Accountability**: Students may choose `"Verified Resident"` as their public feed display label, but this is **not complete anonymity**—authorized hostel administrators can still resolve the author's identity for accountability and moderation. Student IDs and room numbers are never displayed in the public feed.

## Architecture
- `com.tastetrack.model`: Domain entities (`Student`, `Admin`, `ResidentRecord`, `Hostel`, `MealMenu`, `FeedbackPost`, `Comment`, `SupportVote`, `AdminResponse`, `AuditEntry`, `UserSession`, `AppConfig`) and lifecycle enums (`AccountStatus`, `UserRole`, `MealType`, `ComplaintStatus`, `ComplaintTag`, `AuditActionType`).
- `com.tastetrack.security`: `PasswordHasher` (`PBKDF2WithHmacSHA256`), `LoginRateLimiter` (temporary lockout after repeated failed attempts), and `AccessControlException`.
- `com.tastetrack.repository` & `com.tastetrack.repository.file`: Repository interfaces + `LengthPrefixedCodec` + `AtomicFileStore` (atomic `.tmp` swap + `.bak` fallback).
- `com.tastetrack.service`: `AuthService`, `VerificationService`, `MenuService`, `FeedbackService`, `ModerationService`, `ServiceRegistry`, and `DemoDataSeeder`. All status, residency, duplicate, self-support, author-only, and cross-hostel checks are enforced here.
- `com.tastetrack.reporting`: `ReportService` (aggregates category averages strictly from original `FeedbackPost` ratings, handles empty datasets cleanly, exports CSV).
- `com.tastetrack.ui`, `ui.components`, `ui.screens`: Java Swing + Java2D dashboard UI using `CardLayout` across 15 screens and `SwingWorker` for off-EDT persistence.

## Fictional Demo Dataset
On first run (when no administrator exists), the First-Run Setup screen lets you either create your own initial Hostel Administrator or click **"Load Fictional Demo Data Instead"**, which seeds clearly labelled fictional demo data:
- **Cedar Hall Admin**: `warden.cedar` / `CedarAdmin123`
- **Maple Residency Admin**: `warden.maple` / `MapleAdmin123`
- **Approved Student (Cedar Hall)**: `DEMO-CS-101` / `Student123` (Aarav Sharma)
- **Approved Student (Cedar Hall)**: `DEMO-CS-102` / `Student123` (Priya Nair)
- **Pending Student (Cedar Hall)**: `DEMO-CS-103` / `Student123` (Rohan Verma — awaiting in-person verification)
- **Rejected Student (Cedar Hall)**: `DEMO-CS-105` / `Student123` (Kabir Joshi)

## Repository Structure
- `backend/` — Pure Java 21 backend (`pom.xml`, domain models, security, file repositories, business services, Swing desktop UI, embedded `TasteTrackWebServer`, and `TasteTrackTestSuite`).
- `frontend/` — Standalone HTML/CSS/JavaScript web interface (`index.html`, `styles.css`, `app.js`, `config.js`, `favicon.svg`, and `images/`). Can be served directly by `TasteTrackWebServer` or deployed independently to Vercel/Netlify/Cloudflare Pages by setting `window.TASTETRACK_API_BASE` in `frontend/config.js`.

## Build & Run Instructions (Maven + Java 21)
```bash
cd backend

# Compile application and tests
mvn test-compile

# Run the pure-Java automated test suite
java -cp "target/classes;target/test-classes" com.tastetrack.TasteTrackTestSuite

# Package and launch the TasteTrack Swing desktop application
mvn package
java -jar target/tastetrack-1.0.0.jar

# OR launch the responsive Editorial Web UI from repo root (http://localhost:8080)
cd ..
java -jar backend/target/tastetrack-1.0.0.jar --web
```

## Hosting Online (Docker / Render / Railway / Fly.io)
A multi-stage `Dockerfile` is included so you can deploy the TasteTrack Web UI directly from GitHub:
- **Bind Host & Port**: `TasteTrackWebApp` reads `PORT` and `TASTETRACK_DATA_DIR` environment variables (or `--host=0.0.0.0 --port=8080 --no-browser`).
- **Important Persistence Note**: Because TasteTrack uses local `.dat` files (`TASTETRACK_DATA_DIR`), mount a **persistent disk/volume** at `/app/data` on your host platform (e.g., Render Disk or Railway Volume) so data survives restarts/redeploys, and keep the service scaled to **1 instance** (`SingleInstanceLock`).

## End-to-End Demo Walkthrough
1. **First Run / Setup**: Launch TasteTrack. Either create an initial Hostel Admin in the First-Run Setup form or click **Load Fictional Demo Data Instead**.
2. **Student Registration**: Click **New Student? Register Account**, register a new student (e.g. `DEMO-CS-104`, Meera Iyer, Cedar Hall, Room `C-405`), and confirm their status shows **Pending Verification** on sign-in.
3. **Admin Verification**: Sign out and log in as `warden.cedar` / `CedarAdmin123`. Open **Verify Students**, inspect the student's registration beside the **Hostel Resident Register** match, tick **In-person student ID & room verification completed**, and click **Approve Access**.
4. **Student Feedback Submission**: Log in as the newly approved student (`DEMO-CS-104`). Open **Daily Menu**, click **Submit / Edit Feedback** for today's Lunch, rate Taste/Quality/Quantity/Hygiene/Overall (1–5), add a title, description, and complaint tags, optionally check **Hide my display name**, and submit.
5. **Peer Discussion & Support**: Log in as `DEMO-CS-102`, open **Community Feed**, click **Support Concern** on the new post, open the discussion thread, and add a comment and reply.
6. **Admin Moderation & Resolution**: Log back in as `warden.cedar`, open **Moderation & Action**, enter an administrative action note, change status through `ACKNOWLEDGED` / `IN_PROGRESS` / `RESOLVED`, and submit.
7. **Reports Updated**: Open **Reports & Export** to see updated approved student counts, category averages (`n = ...`), complaint counts, most-supported concerns, Java2D charts, and export to CSV.

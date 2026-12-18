# Project Conventions (`deskhub-booking`)

## 1. Tech Stack & Directory Scope
- **Backend:** Java 17, Spring Boot 3, Gradle Wrapper (`deskhub-booking/backend/gradlew.bat`), port `8080`.
- **Database:** MySQL 8 (`deskhub_db`), initialized via `deskhub-booking/database/init.sql`.
- **Frontend:** React + Vite (`deskhub-booking/frontend`), port `5173`.
- **Off-limits files (DO NOT MODIFY):**
  - `sample-agent.diff`
  - `deskhub-booking/.env` (`DESKHUB_TODAY=2026-12-15` must remain unchanged)
  - `deskhub-booking/database/init.sql` (grading may re-run the original `init.sql` or a different dataset with the same schema)

## 2. Naming & Code Standards
- Use meaningful **English** names for all new files, classes, methods, variables, DB tables, and columns.
- Keep existing endpoints (`GET /api/health`, `GET /api/zones`, `POST /api/bookings`) intact without breaking existing behavior (including 14-day max on creation and over-capacity `409` checks).
- **Database schema persistence:** Because `init.sql` drops and recreates `deskhub_db`, any new table (such as extension history) must be automatically created by the backend on startup (e.g., JPA `ddl-auto=update` or `CREATE TABLE IF NOT EXISTS`) so the app works out-of-the-box after running `init.sql`.

## 3. Data, Money, Date & Error Conventions
- **System Date:** Always read `TODAY` from the configured `DESKHUB_TODAY` (`2026-12-15`), never `LocalDate.now()`.
- **Dates:** ISO-8601 `YYYY-MM-DD` (`LocalDate`). Booking duration is inclusive: `endDate - startDate + 1`.
- **Money:** Integer VND (`int` / `long`), rounded to the nearest dong. Never hardcode zone rates, deposits, IDs, or dates.
- **Error Responses:** Always return JSON `{ "error": "<clear message>" }` with:
  - `400 Bad Request`: invalid/missing parameters, wrong types, out-of-range inputs.
  - `404 Not Found`: booking ID does not exist.
  - `409 Conflict`: business rule or state transition violation.

## 4. Verification & Git Hygiene
- Every backend feature must be verified against a running MySQL instance using real HTTP requests (`curl.exe`) for both success and error cases.
- Every frontend change must pass `npm run build` in `deskhub-booking/frontend/` with zero errors and show no red console errors in the browser.
- Never commit `.env`, `backend/build/`, `backend/.gradle/`, or `frontend/node_modules/`.

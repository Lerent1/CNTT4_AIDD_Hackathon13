# Implementation Plan (`deskhub-booking`)

## Step 1: Feature 4.1 – Search Fix, `zoneType` Filter & Check-in
- **Backend:**
  - Update booking search query/filter to `trim()` `q` and match `customer_name` case-insensitively; ignore empty/blank `q`.
  - Add `zoneType` query param validation (`OPEN`, `QUIET`, `PRIVATE`; otherwise `400`) and combine with `status` and `q`.
  - Add `POST /api/bookings/{id}/check-in` validating `404` (missing), `409` (status != `RESERVED` or `TODAY` outside `[startDate, endDate]`), updating status to `ACTIVE`.
- **Frontend:**
  - Add `zoneType` dropdown in filter bar and pass `zoneType` in `fetchBookings`.
  - Add `Check-in` button for `RESERVED` rows and surface API errors clearly.
- **Verification:**
  - Test `GET /api/bookings?q=bui`, `q=%20Ly%20`, `zoneType=QUIET&status=ACTIVE`, `zoneType=INVALID` (`400`).
  - Test Check-in on `#1` (`200`), `#4` (`409`), `#21` (`409`), `#999` (`404`), and verify on UI + reload.
- **Commit:** Commit 3 (`feat: fix customer search, add zoneType filter and check-in`).

## Step 2: Feature 4.2 – Booking Extension & History
- **Database & Backend:**
  - Create `ExtensionHistory` entity/table (`booking_extensions`) auto-created by JPA/Hibernate.
  - Add `POST /api/bookings/{id}/extend` and `GET /api/bookings/{id}/extensions` (or include `history` in extension/booking responses).
  - Enforce `extraDays` (int 1..10 $\rightarrow$ `400`), `404`, status `RESERVED`/`ACTIVE`, `endDate >= TODAY`, max 3 extensions, 20-day customer quota, and full-zone capacity check (`409` per self-decided rule).
  - Calculate tiered fee (5 days 100%, day 6+ 70%), update booking, save history row.
- **Frontend:**
  - Add `Extend` action (modal/form for `extraDays`) and extension history viewer persisted from MySQL.
- **Verification:**
  - Test `extraDays=0/11/"abc"/1.5` (`400`), `#9` 4th extension (`409`), `#1` +5 vs +6 days (20-day quota), `#11` +8 days (cancelled `#12` excluded), `#10` +8 days (`710000` fee), `#5` expired (`409`), and UI reload.
- **Commit:** Commit 4 (`feat: implement booking extension, fee calculation, and history`).

## Step 3: Feature 4.3 – Checkout & Monthly Report
- **Backend:**
  - Add `POST /api/bookings/{id}/checkout` with strict boolean `cardReturned` validation (`400`), `404`, `ACTIVE`-only (`409`), 3-day overstay cap, `200000` card fee, deposit refund/extra charge calculation, `COMPLETED` status, and `checkout_date = TODAY`.
  - Add `GET /api/reports/monthly?month=YYYY-MM` with `400` validation and 3-group aggregation (`OPEN`, `QUIET`, `PRIVATE`) + totals.
- **Frontend:**
  - Add `Checkout` action (with `cardReturned` toggle/checkbox) and Monthly Report section with month selector.
- **Verification:**
  - Test `#5` checkout (`cardReturned=true`), `#6` checkout (`cardReturned=false`, capped 3 days + extraCharge), missing/`"abc"` `cardReturned` (`400`), `#3` full-zone extension (`409`), and `month=2026-11` (`4` bookings, `4190000` total) + `month=2026-13` (`400`).

## Step 4: Code Review (`sample-agent.diff`), Build & Submission
- Inspect `sample-agent.diff` and document the 3 business-rule bugs with real examples and fixes in `submission.md` section 5.
- Run `npm run build` in `deskhub-booking/frontend/`, verify clean `git status`, reset DB with `init.sql` to run final end-to-end UI verification, record real outputs and `git log`/`git diff --stat` into `submission.md`.
- **Commit:** Commit 5 (`feat: add checkout, monthly report, and submission evidence`).

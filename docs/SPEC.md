# Business Specification (`deskhub-booking` – Exam 13)

## 1. Core Domain Rules
- **System Today:** `TODAY = 2026-12-15` (from `DESKHUB_TODAY`).
- **Booking Days:** `days = endDate - startDate + 1` (inclusive).
- **Seat Holding:** Only `RESERVED` and `ACTIVE` bookings hold seats. `CANCELLED` and `COMPLETED` do not hold seats.
- **Zone Capacity:** A zone is full on date `d` when the number of seat-holding bookings covering `d` equals `zone.seat_count`.
- **Same Customer:** Exact match on `customer_name`.

---

## 2. Feature 4.1 – Search Fix, Zone Type Filter, and Check-in

### 2.1 Customer Name Search (`q`)
- Trim leading and trailing whitespace from `q`.
- Match `customer_name` case-insensitively (`contains`).
- If `q` is empty or whitespace-only after trimming, do not filter by customer name.
- Must compose cleanly with `status` and `zoneType`.

### 2.2 Zone Type Filter (`zoneType`)
- Optional query param `zoneType` accepting only `OPEN`, `QUIET`, or `PRIVATE`.
- Any other non-empty value $\rightarrow$ `400`.
- Must compose cleanly with `status` and `q`.
- **UI:** Add a zone type selector dropdown alongside status filter and search input.

### 2.3 Check-in (`RESERVED` $\rightarrow$ `ACTIVE`)
- Booking ID not found $\rightarrow$ `404`.
- Booking status is not `RESERVED` $\rightarrow$ `409`.
- `TODAY` must satisfy `startDate <= TODAY <= endDate`. If `TODAY < startDate` or `TODAY > endDate` $\rightarrow$ `409`.
- On success: update `status = 'ACTIVE'` and return the updated booking.
- **UI:** Show a `Check-in` button on `RESERVED` bookings.

---

## 3. Feature 4.2 – Booking Extension, Fee Calculation & History

### 3.1 Input Validation & Eligibility
- `extraDays` must be an integer from `1` to `10`. Missing, non-integer, decimal, `< 1`, or `> 10` $\rightarrow$ `400`.
- Booking ID not found $\rightarrow$ `404`.
- Only `RESERVED` or `ACTIVE` bookings can be extended (`COMPLETED` or `CANCELLED` $\rightarrow$ `409`).
- Expired booking (`endDate < TODAY`) $\rightarrow$ `409`. (`endDate == TODAY` is still eligible).
- Maximum `3` extensions per booking: if `extension_count >= 3` $\rightarrow$ `409`.
- **20-day Customer Quota:** Sum of days of all `RESERVED` and `ACTIVE` bookings for the same `customer_name` (using `newEndDate = endDate + extraDays` for the booking being extended) must be `<= 20`. If `> 20` $\rightarrow$ `409`. (`CANCELLED` and `COMPLETED` bookings are excluded).
- Note: The 14-day limit applies only when creating a new booking, not when extending.

### 3.2 Extension Fee & Persistence
- Fee based on `zone.daily_rate` (do not mutate `zones.daily_rate`):
  - First 5 extra days: `100%` of `daily_rate` per day.
  - From the 6th extra day onward: `70%` of `daily_rate` per day.
  - Formula: `firstTier = min(extraDays, 5) * dailyRate`, `secondTier = max(0, extraDays - 5) * (dailyRate * 70 / 100)`.
- Update booking: `end_date = newEndDate`, `extension_count += 1`, `extension_fee += fee`.
- Persist a history record in MySQL (`booking_extensions` table) with: `booking_id`, `previous_end_date`, `new_end_date`, `extra_days`, `fee`, `extended_at` (`TODAY`).
- API response includes: updated booking, `fee` (for this extension), and `history` (all extension records for this booking).
- **UI:** Add `Extend` action and a way to view extension history loaded from MySQL (persists across page reloads).

---

## 4. Feature 4.3 – Checkout, Self-Decided Rule & Monthly Report

### 4.1 Checkout (`ACTIVE` $\rightarrow$ `COMPLETED`)
- Booking ID not found $\rightarrow$ `404`.
- Booking status is not `ACTIVE` $\rightarrow$ `409`.
- Request body must include `cardReturned` as a strict boolean (`true` or `false`). Missing, `null`, or non-boolean (e.g., `"abc"`) $\rightarrow$ `400`.
- `overstayDays = max(0, TODAY - endDate)` (early checkout has `0` overstay days and no refund for unused days).
- `overstayFee = min(overstayDays, 3) * zone.daily_rate` (capped at 3 days).
- `cardFee = cardReturned ? 0 : 200000`.
- `totalDeduction (T) = overstayFee + cardFee`:
  - If `deposit >= T`: `refundAmount = deposit - T`, `extraCharge = 0`.
  - If `deposit < T`: `extraCharge = T - deposit`, `refundAmount = 0`.
- Save `overstay_fee`, `card_fee`, `refund_amount`, `extra_charge`, set `status = 'COMPLETED'`, `checkout_date = TODAY`. Return updated booking.
- Once `COMPLETED`, booking cannot be checked in or extended (`409`).

### 4.2 Self-Decided Business Rule – Extending When Zone Is Full
- **Question:** When extending a booking, what should happen if one or more of the added days `[endDate + 1, endDate + extraDays]` fall on a date where the zone is already at full capacity (`seat_count` reached by other `RESERVED`/`ACTIVE` bookings)?
- **Decision:** **Reject the extension with `409 Conflict`** if any added day in `[endDate + 1, endDate + extraDays]` already has `seat_count` other seat-holding bookings (`RESERVED`/`ACTIVE`, excluding the booking being extended).
- **Rationale:** A zone cannot physically accommodate more seats than `seat_count`. Blocking full-capacity extensions prevents double-booking seats already promised to `RESERVED` customers on upcoming dates and keeps pricing deterministic without introducing seat/zone migration.
- **Test Case:** Booking `#3` (`Pham Gia Huy`, Zone `5` – Private Booth 1, `seat_count = 1`, `2026-12-10` to `2026-12-16`, `ACTIVE`). Extending by `extraDays = 2` (new end `2026-12-18`) overlaps with Booking `#4` (`RESERVED`, `2026-12-18` to `2026-12-22`), which already fills `1/1` seat on `2026-12-18` $\rightarrow$ returns `409` `{ "error": "..." }` and leaves `#3` unchanged. Extending `#3` by `extraDays = 1` (to `2026-12-17`, where `0/1` seat is taken) succeeds (`200`).

### 4.3 Monthly Report by Zone Type
- Query param `month` in `YYYY-MM` format. Missing, malformed, or invalid month (e.g. `2026-13`) $\rightarrow$ `400`.
- Include only `COMPLETED` bookings whose `checkout_date` falls in `month` (ignore `start_date`/`end_date`).
- Always return all three groups (`OPEN`, `QUIET`, `PRIVATE`, with `0` count and `0` revenue if empty) plus overall total count and total revenue.
- Booking revenue = `bookingFee + extensionFee + overstayFee + cardFee`.
- **UI:** Month picker and report display section.

---

## 5. Out of Scope (Do Not Implement)
- Modifying `DESKHUB_TODAY` (`2026-12-15`) or `sample-agent.diff`.
- Authentication/authorization, online payment, booking cancellation endpoints, or automatic zone reassignment.
- Hardcoding sample IDs, dates, or amounts from `init.sql`.

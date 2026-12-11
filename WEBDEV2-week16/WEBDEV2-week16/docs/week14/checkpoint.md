# WEBDEV2 Week 14 — F2 Checkpoint

**Student:** kian (2511051)  
**WEBDEV2 Branch:** `week14` (`https://github.com/kianqtyyy/WebDev2/tree/week14`)  
**Related INFOMAN1 Folder:** `week14/` (`https://github.com/kianqtyyy/INFOMAN1/tree/main/week14`)

---

## 1. Executed Test Cases (>= 8 Cases Across Both Resources + Workflow)

| Case | Resource / Flow | Action & Method | Expected / Actual HTTP & UI Outcome |
|---|---|---|---|
| `TC-01` | Appointments (Atomic Book) | `POST /api/appointments/book` (`petId=1, vetId=1, 2026-12-30`) | `201 Created`; UI updates table; MySQL `vet.available_slots` `5 -> 4`, `pet.visit_count` `0 -> 1` |
| `TC-02` | Atomic Rollback (Post-Write Failure) | Repeat `POST /api/appointments/book` (`petId=1, 2026-12-30`) | `409 Conflict` (`uk_pet_appointment_date`); MySQL `available_slots` stays `4`, `visit_count` stays `1` |
| `TC-03` | Appointment Full Update | `PUT /api/appointments/4` (`vetId=2`, `Dental/Updated Exam`, `CONFIRMED`) | `200 OK`; all fields updated & persisted across reload |
| `TC-04` | Appointment Partial Update | `PATCH /api/appointments/4` (`{"status":"COMPLETED"}`) | `200 OK`; only `status` changed, `reason` & `appointmentDate` preserved |
| `TC-05` | Appointment Delete (`204`) | Confirm prompt + `DELETE /api/appointments/4` | `204 No Content`; `request()` returns `null` without JSON parse error; row gone after reload |
| `TC-06` | Owner Create + Update + Delete | `POST /api/owners` → `PUT /api/owners/{id}` → `DELETE /api/owners/{id}` | `201` → `200` → `204` persisted in `owners` table |
| `TC-07` | Referenced Parent Delete Policy | `DELETE /api/owners/1` (has `Pet #1 Buddy`) | `409 Conflict` (`Cannot delete owner ID 1 because they still have registered pets`); UI shows error banner |
| `TC-08` | Validation Error (`400`) | `POST /api/appointments/book` (`petId=0, reason=""`) | `400 Bad Request`; UI lists `petId` & `reason` errors via `textContent`; inputs preserved for correction |
| `TC-09` | Missing Resource (`404`) | `GET /api/appointments/99999` | `404 Not Found` (`Appointment with ID 99999 not found`) |
| `TC-10` | Network Failure Recovery | Stop backend, submit request, restart backend, retry | `request()` catches `TypeError: Failed to fetch`, restores submit button in `finally`, form stays editable for retry |

---

## 2. Automated Tests & Verification Commands
- Command run: `.\mvnw.cmd test` against MySQL 8.0.46 (`vetclinic_finals`).
- Result: **`Tests run: 18, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`).
- Live HTTP & MySQL before/after evidence saved in [`docs/week14/evidence/verification_log.txt`](evidence/verification_log.txt).

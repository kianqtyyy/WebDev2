# WEBDEV2 Week 17 — User Guide

**Application:** Vet Clinic Capstone Portal  
**URL:** `http://localhost:8080/index.html`

---

## 1. Signing In & Role Capabilities
- Open `http://localhost:8080/index.html` in a modern browser.
- Sign in using a provisioned local clinic account:
  - **Reader (`ROLE_READER`):** View paginated appointments, inspect appointment details by ID, browse owners, pets, and veterinarian slot availability. Mutation forms and delete buttons remain hidden, and direct mutating API calls return `403 Forbidden`.
  - **Manager (`ROLE_MANAGER`):** Full appointment CRUD (`POST`, `PUT`, `PATCH`, `DELETE`), owner registration/deletion (`409` protected if owner still has pets), and atomic slot-locked appointment booking (`POST /api/appointments/book`).
- Use **Sign Out** to invalidate the server-side `JSESSIONID` session, rotate CSRF tokens, and reset UI banners cleanly.

---

## 2. Core Workflows
1. **Browse, Filter & Paginate Appointments:** Filter by status (`ALL`, `SCHEDULED`, `CONFIRMED`, `COMPLETED`), adjust page size (max `100`), sort by date/status/ID, and click **Details** or look up an ID directly.
2. **Atomic Booking Workflow (`POST /api/appointments/book`):** Select a pet, select a veterinarian, choose an appointment date, and enter a reason. The backend locks the vet row (`PESSIMISTIC_WRITE`), decrements `available_slots`, increments `visit_count`, and saves the appointment inside one transaction. Duplicate `(petId, appointmentDate)` attempts roll back cleanly with `409 Conflict`.
3. **Owner Directory:** Create new pet owners (email format & required fields validated) or delete owners who no longer have registered pets (`409 Conflict` prevents orphaned history).
4. **Readiness Check:** Automated monitors or operators can poll `GET /api/health` (`200 OK` `{"status":"UP","database":"UP"}`, or `503 Service Unavailable` if MySQL is unreachable).

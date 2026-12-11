# WEBDEV2 Week 14 — F2: Lecture Analysis & Workflow Design

**Student:** kian (2511051)  
**Branch:** `week14` (branched from `week13`)

---

## 1. Form & API Data-Flow Architecture

1. **Relationship Hydration (`app.js`):** On page load (`DOMContentLoaded`), `loadDropdownOptions()` fetches `GET /api/pets` and `GET /api/vets`, populating `<select id="appt-pet">` and `<select id="appt-vet">` with numeric IDs in `option.value` and human-readable names/slots in `option.textContent`.
2. **Stateful Form Submission:** Submit handlers call `event.preventDefault()`, disable submit buttons while pending, call `request(path, options)`, preserve user input on error so validation failures remain editable, and restore button state inside `finally`.
3. **Response Distinction (`request()` helper):** `204 No Content` resolves to `null` without calling `response.json()`; `4xx`/`5xx` JSON payloads (`ErrorResponse`) surface `body.message` and field-level `body.errors` via `textContent`.

---

## 2. `PUT` vs `PATCH` Distinction

- **`PUT /api/appointments/{id}` (Edit Form):** Replaces the full updatable appointment representation (`petId`, `vetId`, `appointmentDate`, `reason`, `status`). Missing required fields are rejected (`400 Bad Request`).
- **`PATCH /api/appointments/{id}` ("Complete (PATCH)" Action):** Sends only `{"status": "COMPLETED"}` to update a documented subset without requiring or altering `petId`, `vetId`, `appointmentDate`, or `reason`.

---

## 3. Three-Layer Validation & Delete Policy

| Layer | Responsibility | Example in Project |
|---|---|---|
| **Browser (Vanilla JS)** | Usability hints, `required`/`minlength` attributes, preventing duplicate submit clicks | Disables `#appt-submit-btn` during request; restores in `finally` |
| **Spring Boot (DTO + Service)** | Authoritative Bean Validation (`@Valid`), business-rule checks (`409` delete guard) | `CreateOwnerRequest` (`@Email`, `@NotBlank`, `@Size`), `OwnerService.delete()` |
| **MySQL 8.0.46** | Non-bypassable structural integrity (`NOT NULL`, `UNIQUE`, foreign keys) | `uk_pet_appointment_date` on `(pet_id, appointment_date)`, `owners.email` `UNIQUE` |

**Deliberate Delete Policy (`Owner` → `Pet`):** Deleting an `Owner` who still has registered `Pet` rows is rejected with **`409 Conflict`** (`Cannot delete owner ID 1 because they still have registered pets`) rather than cascade-deleting patient history.

---

## 4. Atomic Business Workflow & Transaction Boundary (`POST /api/appointments/book`)

- **Why One Endpoint:** The frontend invokes a single endpoint (`POST /api/appointments/book`) instead of chaining separate client-side calls.
- **Service `@Transactional` + Concurrency Lock (`AppointmentService.bookAppointmentAtomic`):**
  1. Acquires a row lock on `Veterinarian` (`@Lock(LockModeType.PESSIMISTIC_WRITE)` → `SELECT ... FOR UPDATE`) and verifies `availableSlots > 0`.
  2. Write 1: Decrements `veterinarian.available_slots` (`saveAndFlush`).
  3. Write 2: Increments `pet.visit_count` (`saveAndFlush`).
  4. Write 3: Inserts `appointments` row (`saveAndFlush`). If `uk_pet_appointment_date` or any post-write invariant fails, the runtime `DataIntegrityViolationException` exits the `@Transactional` proxy and MySQL rolls back Writes 1 and 2 automatically.

---

## 5. Repaired Integration Issue

- **Symptom:** In the initial Week 13/14 `Pet` schema, `Veterinarian` lacked capacity tracking (`available_slots`) and `Pet` lacked `visit_count`, meaning booking an appointment only touched one table and `AppointmentController` could not expose `Location: /api/appointments/{id}` cleanly from `/api/appointments/book` if using `fromCurrentRequest()`.
- **Root Cause & Fix:** Added `availableSlots` (`Veterinarian`), `visitCount` (`Pet`), `findByIdForUpdate` (`PESSIMISTIC_WRITE`), and used `ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/appointments/{id}")` for `/book` so `Location` points to the canonical resource URL.

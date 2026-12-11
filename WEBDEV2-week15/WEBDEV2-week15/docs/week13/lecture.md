# WEBDEV2 Week 13 — F1: Lecture Analysis & Architecture

**Student:** kian (2511051)  
**Branch:** `week13` (branched from `week11`)

---

## 1. Baseline Audit (From `week11`)

- **Continued Project:** Vet Clinic Management System (`com.example.tasktracker` Spring Boot 4.1.1 / Java 17 / MySQL 8.0.46).
- **Existing Domain Tables (4 core tables):** `owners` (1:N → `pet`), `pet`, `veterinarians`, `appointments` (N:M association entity between `pet` and `veterinarians` with `uk_pet_appointment_date`).
- **Preserved Week 11 Capabilities:**
  - Bean Validation (`@NotBlank`, `@Size`, `@Min`, `@Email`, `@NotNull`) + `@Valid` on controller bodies.
  - Centralized `GlobalExceptionHandler` returning `ErrorResponse` (`status`, `message`, `timestamp`, `errors`).
  - Paginated & filtered `GET /api/appointments` returning `Page<AppointmentResponseDTO>` with max size cap (`100`).
- **Repairs / Extensions Applied in Week 13:**
  - Switched default datasource target to shared Finals database `vetclinic_finals`.
  - Added `GET /api/vets` (`VetController` + `VetResponseDTO`) so the frontend can display veterinarians alongside appointments and owners without exposing JPA entities.
  - Added `Owner`, `Pet`, `Veterinarian`, and `Appointment` seed data in `PetDataSeeder` for immediate non-empty read verification.
  - Added a decoupled vanilla HTML/CSS/JS frontend (`src/main/resources/static/index.html`, `styles.css`, `app.js`).

---

## 2. Responsibility Split & Data-Flow Diagram

```text
+--------------------------+        HTTP + JSON (DTOs)        +------------------------------+       JDBC / SQL       +-------------------+
|  Vanilla JS Browser UI   |  ----------------------------->  |   Spring Boot REST API       |  ------------------>  |    MySQL 8.0.46   |
|  (index.html, app.js)    |  <-----------------------------  |  Controller -> Service ->    |  <------------------  | (vetclinic_finals)|
|                          |   200 Page<DTO> / 404 ErrorDTO   |  Repository (Entity -> DTO)  |   Rows / Constraints  |                   |
+--------------------------+                                  +------------------------------+                       +-------------------+
  Owns: DOM rendering,                                          Owns: validation, business                             Owns: relational tables,
  textContent XSS safety,                                       rules, pagination cap, DTO                             FKs, UNIQUE keys,
  loading/empty/error UI                                        projection inside @Transactional                       data durability
```

The browser never connects to MySQL and never receives raw JPA entity graphs or database credentials.

---

## 3. Endpoint Contract Table

| Method & Path | Query / Request Params | Success Shape & Code | Error Shape & Codes |
|---|---|---|---|
| `GET /api/appointments` | `page` (0), `size` (20, max 100), `sort` (`id`), `direction` (`asc`/`desc`), `status` (optional) | `200 OK` — `Page<AppointmentResponseDTO>` (`content: [...]`, `totalElements`, `totalPages`, `size`, `number`) | `500` `ErrorResponse` |
| `GET /api/appointments/{id}` | Path `id` (`Long`) | `200 OK` — `AppointmentResponseDTO` (`id`, `petId`, `petName`, `vetId`, `vetName`, `appointmentDate`, `reason`, `status`) | `404 Not Found` — `ErrorResponse` (`status: 404`, `message`, `timestamp`, `errors: null`) |
| `POST /api/appointments` | `CreateAppointmentRequest` JSON | `201 Created` + `Location` + `AppointmentResponseDTO` | `400` validation `ErrorResponse`, `404` missing FK, `409` duplicate date |
| `PUT /api/appointments/{id}` | Path `id` + `UpdateAppointmentRequest` JSON | `200 OK` — `AppointmentResponseDTO` | `400`, `404`, `409` `ErrorResponse` |
| `PATCH /api/appointments/{id}` | Path `id` + partial `UpdateAppointmentRequest` JSON | `200 OK` — `AppointmentResponseDTO` | `400`, `404`, `409` `ErrorResponse` |
| `DELETE /api/appointments/{id}` | Path `id` (`Long`) | `204 No Content` | `404 Not Found` — `ErrorResponse` |
| `GET /api/owners` | None | `200 OK` — `List<OwnerResponseDTO>` | `500` `ErrorResponse` |
| `GET /api/owners/{id}` | Path `id` (`Long`) | `200 OK` — `OwnerResponseDTO` | `404` `ErrorResponse` |
| `POST /api/owners` | `CreateOwnerRequest` JSON | `201 Created` + `Location` + `OwnerResponseDTO` | `400`, `409` `ErrorResponse` |
| `GET /api/vets` | None | `200 OK` — `List<VetResponseDTO>` | `500` `ErrorResponse` |

---

## 4. Origins, CORS, and DTO Boundaries

- **Origin Definition:** An origin is the tuple `(scheme, host, port)`. `http://localhost:5500` (local static server) and `http://localhost:8080` (Spring Boot) are **different origins**.
- **Scoped CORS Policy (`WebConfig.java`):** Restricts `/api/**` to explicit local origins (`http://localhost:3000`, `http://localhost:5500`, `http://127.0.0.1:5500`, `http://localhost:8080`) with explicit methods (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`) and headers (`Content-Type`, `X-XSRF-TOKEN`, `Accept`), avoiding `mode: "no-cors"` (which yields unusable opaque responses). CORS is a browser policy, not backend authentication.
- **DTO Boundaries (`spring.jpa.open-in-view=false`):** `Appointment.pet` and `Appointment.veterinarian` are `FetchType.LAZY`. `AppointmentService` maps entities to `AppointmentResponseDTO` inside `@Transactional(readOnly = true)` using `@EntityGraph` repository queries, guaranteeing lazy proxies never leak into Jackson JSON serialization.

---

## 5. DevTools Network Diagnosis Example

- **Symptom:** Initially testing a paged list consumer that expected `Array.isArray(response)` failed to render rows (`Unexpected list response`), while calling `/api/appointments` from a separate static port (`http://localhost:5500`) without that origin in `WebConfig` triggers a browser CORS preflight block.
- **Network Inspection & Root Cause:**
  1. `GET /api/appointments?page=0&size=5&sort=id&direction=asc` returns HTTP `200` with a Spring `Page` JSON wrapper `{ "content": [...], "totalElements": 3, "totalPages": 1 }`, **not** a top-level JSON array.
  2. `OPTIONS /api/appointments` with `Origin: http://localhost:5500` requires `Access-Control-Allow-Origin: http://localhost:5500` in response headers.
- **Fix & Verification:** Unwrapped `page.content` in `app.js` (`const rows = page.content; if (!Array.isArray(rows)) ...`) and added `http://localhost:5500` to `WebConfig.addCorsMappings`. Confirmed via `curl.exe -i -X OPTIONS` (`Access-Control-Allow-Origin: http://localhost:5500`) and live `GET` returning 3 rows matching MySQL `SELECT`.

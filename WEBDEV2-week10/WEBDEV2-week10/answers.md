# WEBDEV2 — Lab 10: Capstone Milestone 3 — RESTful CRUD API

**Name:** kian  
**Student ID:** 2511051  
**Repository:** https://github.com/kianqtyyy/WebDev2/tree/week10  
**Date:** 2026-12-09

---

## Task 1 — URL Design & Controller Skeleton

### Primary Capstone Resource: `Appointment` (`/api/appointments`)

| Operation | HTTP Method | URL Pattern | Request Body | Expected Status Codes |
|---|---|---|---|---|
| List all appointments | `GET` | `/api/appointments` | None | `200 OK` (`[]` if empty) |
| Get appointment by ID | `GET` | `/api/appointments/{id}` | None | `200 OK`, `404 Not Found` |
| Create appointment | `POST` | `/api/appointments` | `CreateAppointmentRequest` | `201 Created` (+ `Location`), `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| Replace appointment (full) | `PUT` | `/api/appointments/{id}` | `UpdateAppointmentRequest` | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| Update appointment (partial) | `PATCH` | `/api/appointments/{id}` | `UpdateAppointmentRequest` | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| Delete appointment | `DELETE` | `/api/appointments/{id}` | None | `204 No Content`, `404 Not Found` |

*(Initial skeleton committed in `9744e6a` with `@RestController @RequestMapping("/api/appointments")` and all mapping annotations compiling cleanly.)*

---

## Task 2 — GET Endpoints (`200` / `404`) & `AppointmentResponseDTO`

### `AppointmentResponseDTO.java`
Exposes `id`, `petId`, `petName`, `vetId`, `vetName`, `appointmentDate`, `reason`, `status` — no JPA entity references or internal lazy-loaded collections.

### `toDTO(Appointment)` in `AppointmentService.java`
```java
public AppointmentResponseDTO toDTO(Appointment entity) {
    return new AppointmentResponseDTO(
            entity.getId(),
            entity.getPet().getId(),
            entity.getPet().getName(),
            entity.getVeterinarian().getId(),
            entity.getVeterinarian().getFullName(),
            entity.getAppointmentDate(),
            entity.getReason(),
            entity.getStatus()
    );
}
```

### Executed GET Responses
- **Empty list check (`AppointmentApiIntegrationTests`):** `GET /api/appointments` → **`200 OK`** `[]`
- **Existing ID (`GET /api/appointments/3`):** **`200 OK`**
  ```json
  {"id":3,"petId":1,"petName":"Buddy","vetId":1,"vetName":"Dr. Elena Ramos","appointmentDate":"2026-12-01","reason":"Annual checkup","status":"SCHEDULED"}
  ```
- **Non-existent ID (`GET /api/appointments/99999`):** **`404 Not Found`**

---

## Task 3 — POST Endpoint (`201 Created` + `Location` Header)

### `CreateAppointmentRequest.java`
Contains `@NotNull petId`, `@NotNull vetId`, `@NotNull appointmentDate`, `@NotBlank reason`, and optional `status` (defaults to `"SCHEDULED"` in `AppointmentService`). Excludes `id`.

### Controller `createAppointment` Method
```java
@PostMapping
public ResponseEntity<AppointmentResponseDTO> createAppointment(
        @Valid @RequestBody CreateAppointmentRequest request) {
    AppointmentResponseDTO created = appointmentService.create(request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
            .toUri();
    return ResponseEntity.created(location).body(created);
}
```

### Live Response
`POST /api/appointments` with `{"petId":1,"vetId":1,"appointmentDate":"2026-12-01","reason":"Annual checkup"}`:
- **Status:** `201 Created`
- **`Location` header:** `http://127.0.0.1:8080/api/appointments/3`
- **Body:** `{"id":3,"petId":1,"petName":"Buddy","vetId":1,"vetName":"Dr. Elena Ramos","appointmentDate":"2026-12-01","reason":"Annual checkup","status":"SCHEDULED"}`

---

## Task 4 — `PUT`, `PATCH`, and `DELETE`

### `UpdateAppointmentRequest.java`
Contains nullable `petId`, `vetId`, `appointmentDate`, `reason`, and `status`.
- **`PUT /api/appointments/{id}`:** Validates all required fields (`400 Bad Request` if incomplete), overwrites all fields, returns `200 OK` or `404 Not Found`.
- **`PATCH /api/appointments/{id}`:** Updates only non-null fields, preserves remaining fields, returns `200 OK` or `404 Not Found`.
- **`DELETE /api/appointments/{id}`:** Deletes if present (`204 No Content`), returns `404 Not Found` if missing (including on a second call).

### Live Evidence
1. **`PUT /api/appointments/3`** → **`200 OK`**
   ```json
   {"id":3,"petId":1,"petName":"Buddy","vetId":2,"vetName":"Dr. Marco Silva","appointmentDate":"2026-12-02","reason":"Dental cleaning","status":"CONFIRMED"}
   ```
2. **`PATCH /api/appointments/3`** (`{"status":"COMPLETED"}`) → **`200 OK`** (only `status` changed; `reason` stayed `"Dental cleaning"` and `appointmentDate` stayed `"2026-12-02"`):
   ```json
   {"id":3,"petId":1,"petName":"Buddy","vetId":2,"vetName":"Dr. Marco Silva","appointmentDate":"2026-12-02","reason":"Dental cleaning","status":"COMPLETED"}
   ```
3. **`DELETE /api/appointments/3`** → **`204 No Content`**
4. **Second `DELETE /api/appointments/3`** → **`404 Not Found`**

---

## Task 5 — DTO Layer Audit, `409 Conflict`, and Milestone 3 Smoke Check

### DTO Classes Used by `AppointmentController` (No Entity Types in Controller Signatures)
- `AppointmentResponseDTO`
- `CreateAppointmentRequest`
- `UpdateAppointmentRequest`

### `409 Conflict` Business-Rule Scenario
Booking a second appointment for the same `petId` (`1`) on the same `appointmentDate` (`2026-12-01`) triggers `DuplicateAppointmentException`, handled via:
```java
@ExceptionHandler(DuplicateAppointmentException.class)
public ResponseEntity<String> handleDuplicateAppointment(DuplicateAppointmentException ex) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(ex.getMessage());
}
```
- **Observed Response:** `409 Conflict` (`"Pet ID 1 already has an appointment on 2026-12-01"` in `AppointmentApiIntegrationTests`).

### Milestone 3 Six-Step Smoke Check (Passed in `AppointmentApiIntegrationTests` & Live JAR)
1. `POST /api/appointments` → **`201 Created`** (`Location` header + DTO body)
2. `GET /api/appointments/{id}` → **`200 OK`**
3. `PUT /api/appointments/{id}` → **`200 OK`** (full replacement)
4. `PATCH /api/appointments/{id}` → **`200 OK`** (only `status` updated)
5. `DELETE /api/appointments/{id}` → **`204 No Content`**
6. `GET /api/appointments/{id}` → **`404 Not Found`**

Automated test suite (`.\mvnw.cmd test` against MySQL `webdev2_week10`): **`Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`**.

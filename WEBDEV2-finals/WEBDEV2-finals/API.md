# Vet Clinic Capstone REST API Documentation

**Base URL:** `http://localhost:8080`  
**Authentication:** Server-side `HttpOnly` session cookie (`JSESSIONID`) + `X-CSRF-TOKEN` header on all `POST`/`PUT`/`PATCH`/`DELETE` requests.  
**CORS Permitted Origins:** `http://localhost:3000`, `http://localhost:5500`, `http://127.0.0.1:5500`, `http://localhost:8080`

---

## 0. Authentication & CSRF (`/api/auth`)

- `GET /api/auth/csrf` — Returns `{ headerName, parameterName, token }` for mutating `fetch` requests (`200 OK`, public).
- `POST /api/auth/login` — Authenticates `{ username, password }` against BCrypt hashes (`200 OK` `{ username, roles }`, `401 Unauthorized` on invalid credentials; requires `X-CSRF-TOKEN`).
- `POST /api/auth/logout` — Invalidates session and clears CSRF context (`200 OK`; requires `X-CSRF-TOKEN`).
- `GET /api/auth/me` — Returns `{ username, roles }` for current session (`200 OK`, or `401 Unauthorized` if anonymous).

---

## Standard Error Format (`ErrorResponse`)

All validation, not-found, conflict, and unexpected errors return:

```json
{
  "status": 400,
  "message": "Validation failed",
  "timestamp": "2026-12-09T21:47:38.8524871",
  "errors": [
    { "field": "petId", "message": "petId must be at least 1" }
  ]
}
```
(`errors` is `null` for non-validation errors such as `404` or `409`.)

---

## 1. Appointments (`/api/appointments`)

### `GET /api/appointments`
Returns a paginated and optionally status-filtered list of clinic appointments.

- **Query Parameters:**
  - `page` (`int`, optional, default `0`) — zero-based page index
  - `size` (`int`, optional, default `20`, max `100`) — page size (values above `100` are capped to `100`)
  - `sort` (`string`, optional, default `id`) — sort field (`id`, `appointmentDate`, `status`, `reason`)
  - `direction` (`string`, optional, default `asc`) — `asc` or `desc`
  - `status` (`string`, optional) — case-insensitive status filter (e.g., `SCHEDULED`, `CONFIRMED`, `COMPLETED`)
- **Responses:**
  - `200 OK`: Spring `Page<AppointmentResponseDTO>` JSON (`content`, `totalElements`, `totalPages`, `size`, `number`).

**Example Response (`200 OK`):**
```json
{
  "content": [
    {
      "id": 4,
      "petId": 1,
      "petName": "Buddy",
      "vetId": 1,
      "vetName": "Dr. Elena Ramos",
      "appointmentDate": "2026-12-11",
      "reason": "Annual Vaccination",
      "status": "SCHEDULED"
    }
  ],
  "size": 5,
  "number": 0,
  "totalElements": 1,
  "totalPages": 1
}
```

### `GET /api/appointments/{id}`
Retrieves a single appointment by its ID.

- **Responses:**
  - `200 OK`: `AppointmentResponseDTO`
  - `404 Not Found`: `ErrorResponse` (`Appointment with ID {id} not found`)

**Example Response (`404 Not Found`):**
```json
{
  "status": 404,
  "message": "Appointment with ID 99999 not found",
  "timestamp": "2026-12-09T21:46:24.3610759",
  "errors": null
}
```

### `POST /api/appointments`
Creates a new appointment for a pet and veterinarian, returning `201 Created` with a `Location` header.

- **Request Body (`CreateAppointmentRequest`):**
  - `petId` (`Long`, required, `@Min(1)`)
  - `vetId` (`Long`, required, `@Min(1)`)
  - `appointmentDate` (`LocalDate` `YYYY-MM-DD`, required)
  - `reason` (`String`, required, `@NotBlank`, `@Size(min=3, max=255)`)
  - `status` (`String`, optional, `@Size(max=30)`, defaults to `"SCHEDULED"`)
- **Responses:**
  - `201 Created`: `AppointmentResponseDTO` + `Location: /api/appointments/{id}`
  - `400 Bad Request`: `ErrorResponse` with `errors` array
  - `404 Not Found`: `ErrorResponse` if `petId` or `vetId` does not exist
  - `409 Conflict`: `ErrorResponse` if the pet already has an appointment on `appointmentDate`

**Example Request & Response (`201 Created`):**
```json
// Request
{
  "petId": 1,
  "vetId": 1,
  "appointmentDate": "2026-12-11",
  "reason": "Annual Vaccination"
}

// Response
{
  "id": 4,
  "petId": 1,
  "petName": "Buddy",
  "vetId": 1,
  "vetName": "Dr. Elena Ramos",
  "appointmentDate": "2026-12-11",
  "reason": "Annual Vaccination",
  "status": "SCHEDULED"
}
```

### `POST /api/appointments/book`
Atomically locks the veterinarian row (`SELECT ... FOR UPDATE`), decrements `available_slots`, increments `pet.visit_count`, and creates the appointment inside a single `@Transactional` boundary (`201 Created`, or `409 Conflict` with full rollback on duplicate `(petId, appointmentDate)` or zero available slots).

### `PUT /api/appointments/{id}`
Fully replaces all fields of an existing appointment.

- **Request Body (`UpdateAppointmentRequest`):**
  - `petId` (`Long`, required for PUT, `@Min(1)`)
  - `vetId` (`Long`, required for PUT, `@Min(1)`)
  - `appointmentDate` (`LocalDate`, required for PUT)
  - `reason` (`String`, required for PUT, `@Size(min=3, max=255)`)
  - `status` (`String`, required for PUT, `@Size(max=30)`)
- **Responses:** `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict`.

### `PATCH /api/appointments/{id}`
Partially updates only the non-null fields provided in the request body.

- **Request Body (`UpdateAppointmentRequest`):** All fields optional (`petId`, `vetId`, `appointmentDate`, `reason`, `status`).
- **Responses:** `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict`.

**Example Request (`PATCH /api/appointments/4`):**
```json
{ "status": "COMPLETED" }
```

### `DELETE /api/appointments/{id}`
Deletes an appointment by ID.

- **Responses:**
  - `204 No Content`: Appointment deleted
  - `404 Not Found`: `ErrorResponse` if ID does not exist (including repeated DELETE calls)

---

## 2. Owners (`/api/owners`)

### `GET /api/owners`
Lists all registered pet owners as `OwnerResponseDTO` items (`200 OK`).

### `GET /api/owners/{id}`
Retrieves one pet owner by ID (`200 OK`, or `404 Not Found` with `ErrorResponse`).

### `POST /api/owners`
Creates a new pet owner with Bean Validation (`201 Created` + `Location`, `400 Bad Request` on invalid email/blank name, `409 Conflict` on duplicate email).

### `PUT /api/owners/{id}`
Updates an existing pet owner (`200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` on duplicate email).

### `DELETE /api/owners/{id}`
Deletes an owner if no pets reference them (`204 No Content`), returning `409 Conflict` if the owner still has registered pets.

- **Request Body (`CreateOwnerRequest`):**
  - `fullName` (`String`, required, `@NotBlank`, `@Size(min=2, max=120)`)
  - `email` (`String`, required, `@NotBlank`, `@Email`, `@Size(max=120)`)
  - `phone` (`String`, optional, `@Size(max=25)`)

**Example Request & Response (`201 Created`):**
```json
// Request
{
  "fullName": "kianqtyyy",
  "email": "kiandaveigh.estigoy@lorma.edu",
  "phone": "09171234567"
}

// Response
{
  "id": 1,
  "fullName": "kianqtyyy",
  "email": "kiandaveigh.estigoy@lorma.edu",
  "phone": "09171234567"
}
```

---

## 3. Clinic Pets (`/api/pets`)

- `GET /api/pets` — Lists all clinic pets (`200 OK`).
- `GET /api/pets/{id}` — Fetches a single pet by ID (`200 OK`, `404 Not Found` `ErrorResponse`).
- `POST /api/pets` — Registers a pet (`201 Created`, `400 Bad Request`, `409 Conflict`).
- `PUT /api/pets/{id}` — Updates a pet (`200 OK`, `404 Not Found` `ErrorResponse`).
- `DELETE /api/pets/{id}` — Removes a pet (`204 No Content`, `404 Not Found` `ErrorResponse`).
- `GET /api/pets/species?name={species}` — Filters pets by species (`200 OK`).
- `GET /api/pets/search?keyword={keyword}` — Searches pets by name substring (`200 OK`).
- `GET /api/pets/species-list` — Lists distinct pet species (`200 OK`).
- `POST /api/pets/batch` — Transactionally registers a batch of pets (`201 Created`, `409 Conflict` rollback on duplicate microchip).

---

## 4. Veterinarians (`/api/vets`)

- `GET /api/vets` — Lists all clinic veterinarians (`VetResponseDTO`: `id`, `licenseNumber`, `fullName`, `specialization`, `availableSlots`) (`200 OK`).

---

## 5. System Health (`/api/health`)

- `GET /api/health` — Public database-backed readiness check running `SELECT 1` (`200 OK` `{"status":"UP","database":"UP"}`, or `503 Service Unavailable` `{"status":"DOWN","database":"DOWN"}` without exposing secrets or stack traces).

# WEBDEV2 — Lab 11: Capstone Milestone 3 — Complete Core REST API

**Name:** kian  
**Student ID:** 2511051  
**Repository:** https://github.com/kianqtyyy/WebDev2/tree/week11  
**Date:** 2026-12-09

---

## Task 1 — Input Validation on Request DTOs

Bean Validation annotations were added to every request DTO and `@Valid` was added to every `@RequestBody` endpoint in `AppointmentController` (`POST`, `PUT`, `PATCH`) and `OwnerController` (`POST`):
- `CreateAppointmentRequest.java`: `@NotNull` + `@Min(1)` on `petId` and `vetId`, `@NotNull` on `appointmentDate`, `@NotBlank` + `@Size(min = 3, max = 255)` on `reason`, `@Size(max = 30)` on `status`.
- `UpdateAppointmentRequest.java`: `@Min(1)` on `petId` and `vetId`, `@Size(min = 3, max = 255)` on `reason`, `@Size(max = 30)` on `status`.
- `CreateOwnerRequest.java`: `@NotBlank` + `@Size(min = 2, max = 120)` on `fullName`, `@NotBlank` + `@Email` + `@Size(max = 120)` on `email`, `@Size(max = 25)` on `phone`.

### Observed `400 Bad Request` Response (`POST /api/appointments` with `petId=0, reason=""`)
```json
{
  "status": 400,
  "message": "Validation failed",
  "timestamp": "2026-12-09T21:47:38.8524871",
  "errors": [
    { "field": "reason", "message": "reason must be between 3 and 255 characters" },
    { "field": "petId", "message": "petId must be at least 1" },
    { "field": "reason", "message": "reason is required" }
  ]
}
```

---

## Task 2 — Global Exception Handler & `ErrorResponse`

- `ErrorResponse.java`: defines `status`, `message`, `timestamp`, and nullable `errors` (`List<FieldError>` with `field` and `message`).
- `ResourceNotFoundException.java`: custom `RuntimeException` thrown by `AppointmentService`, `OwnerService`, and `PetService` when a record is missing.
- `GlobalExceptionHandler.java` (`@RestControllerAdvice`): handles `MethodArgumentNotValidException` (`400`), `HttpMessageNotReadableException` (`400`), `ResourceNotFoundException` (`404`), `DuplicateAppointmentException` / `DataIntegrityViolationException` (`409`), `ResponseStatusException`, and generic `Exception` (`500`).

### Observed `404 Not Found` Response (`GET /api/appointments/99999`)
```json
{
  "status": 404,
  "message": "Appointment with ID 99999 not found",
  "timestamp": "2026-12-09T21:46:24.3610759",
  "errors": null
}
```

---

## Task 3 — CORS Configuration (`WebConfig.java`)

`WebConfig.java` implements `WebMvcConfigurer` for `/api/**` allowing `http://localhost:3000`, methods `GET, POST, PUT, PATCH, DELETE, OPTIONS`, headers `*`, and `allowCredentials(true)`.

### Observed `curl.exe -i -s -X OPTIONS` Output
```http
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Access-Control-Allow-Origin: http://localhost:3000
Access-Control-Allow-Methods: GET,POST,PUT,PATCH,DELETE,OPTIONS
Access-Control-Allow-Credentials: true
Access-Control-Max-Age: 1800
```

---

## Task 4 — Pagination, Filtering, and Max Size Cap

- `GET /api/appointments` accepts `page` (default `0`), `size` (default `20`, capped at `100`), `sort` (default `id`), `direction` (default `asc`), and optional `status` filter.
- `AppointmentRepository` defines `@EntityGraph(attributePaths = {"pet", "veterinarian"})` on `findAll(Pageable)` and `findByStatusIgnoreCase(String, Pageable)`.

### Observed Responses
1. **Paginated (`GET /api/appointments?page=0&size=5&sort=id&direction=asc`):**
   `size: 5`, `totalElements: 2`, `totalPages: 1`, `content` array of `AppointmentResponseDTO` objects.
2. **Filtered (`GET /api/appointments?status=SCHEDULED`):**
   Returns only `SCHEDULED` appointments in `content`.
3. **Max Size Cap (`GET /api/appointments?size=999`):**
   `"pageable": { "pageSize": 100, ... }, "size": 100` — confirms `999` is capped at `100`.

---

## Task 5 — API Documentation & Test Collection

- Complete endpoint documentation added in [`API.md`](API.md).
- Postman v2.1 collection (`Week11 - kian API`) exported and committed as [`api_tests.json`](api_tests.json) (13 requests covering happy paths, `400` validation errors, `404` not found, CORS `OPTIONS`, pagination, status filtering, and `size=999` cap).
- Automated integration suite (`.\mvnw.cmd test` against MySQL `webdev2_week11`) passed **`15/15`** tests (`AppointmentApiIntegrationTests`: 3, `PetIntegrationTests`: 3, `RelationshipAndCapstoneTests`: 5, `TasktrackerApplicationTests`: 4).

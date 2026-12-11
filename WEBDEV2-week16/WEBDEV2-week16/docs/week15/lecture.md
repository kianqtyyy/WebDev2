# WEBDEV2 Week 15 — F3: Lecture Analysis (Authentication & Authorization)

**Student:** kian (2511051)  
**Branch:** `week15` (branched from `week14`)

---

## 1. Permission Matrix & Boundary Design

| Endpoint / Action | Anonymous | `ROLE_READER` (`clinic_reader`) | `ROLE_MANAGER` (`clinic_manager`) |
|---|---|---|---|
| `GET /`, `/index.html`, `/styles.css`, `/app.js`, `/api/auth/csrf` | `200 OK` | `200 OK` | `200 OK` |
| `POST /api/auth/login`, `POST /api/auth/logout` (with CSRF) | `200` / `401` | `200 OK` | `200 OK` |
| `GET /api/auth/me` | `401 Unauthorized` | `200 OK` | `200 OK` |
| `GET /api/appointments/**`, `/api/owners/**`, `/api/pets/**`, `/api/vets/**` | `401 Unauthorized` | `200 OK` | `200 OK` |
| `POST / PUT / PATCH / DELETE /api/**` (with valid CSRF) | `401` / `403` | `403 Forbidden` | `200` / `201` / `204` |

- **Authentication vs. Authorization:** Authentication verifies *who* the requester is (`ClinicUserDetailsService` + `BCryptPasswordEncoder` via `AuthenticationManager`), whereas authorization enforces *what* that identity may do at both the HTTP filter chain (`SecurityConfig`) and service method boundary (`@PreAuthorize("hasRole('MANAGER')")`).
- **Frontend vs. Backend:** `app.js` hides mutation forms and action buttons for `ROLE_READER`, but `SecurityConfig` and `@PreAuthorize` reject direct `curl`/API mutation calls independently.
- **Database Account Separation:** MySQL runtime grants (`SELECT, INSERT, UPDATE, DELETE` on `vetclinic_finals.*` for `vetclinic_app`) enforce least privilege at the DB tier, while Spring Security enforces per-user application roles (`ROLE_READER` vs `ROLE_MANAGER`).

---

## 2. Session-Based Auth, Password Encoding & CSRF vs. CORS

- **Session Design (`HttpOnly` + `SameSite=Lax`):** `SecurityConfig` uses Spring Security's `HttpSessionSecurityContextRepository` with `SessionCreationPolicy.IF_REQUIRED` and disables `formLogin` and `httpBasic` so unauthenticated API calls return structured JSON `401` (`ErrorResponse`) rather than redirecting `fetch()` to an HTML login page. Session IDs are never stored in `localStorage`.
- **Password Handling:** `app_users.password_hash` stores `BCryptPasswordEncoder` (`$2a$10$...`) hashes; `passwordHash` is never returned in any DTO (`AuthUserResponse` returns `username` and `roles` only) and raw passwords are never logged.
- **CSRF vs. CORS:**
  - **CORS (`WebConfig`)** controls which browser origins (`localhost:3000`, `localhost:5500`, `localhost:8080`) may read responses cross-origin; it is NOT authentication.
  - **CSRF (`HttpSessionCsrfTokenRepository` + `CsrfTokenRequestAttributeHandler`)** protects session-authenticated mutations (`POST`, `PUT`, `PATCH`, `DELETE`) against cross-site request forgery. `app.js` loads the token from `GET /api/auth/csrf` into memory, sends `credentials: "same-origin"` + `X-CSRF-TOKEN`, and refreshes the token after `login` and `logout` (because `AuthController.login` calls `request.changeSessionId()` and rotates the CSRF token).

# WEBDEV2 Week 15 — F3 Checkpoint

**Student:** kian (2511051)  
**WEBDEV2 Branch:** `week15` (`https://github.com/kianqtyyy/WebDev2/tree/week15`)  
**Related INFOMAN1 Folder:** `week15/` (`https://github.com/kianqtyyy/INFOMAN1/tree/main/week15`)

---

## 1. Local Account Provisioning & Runtime DB User (No Secrets Committed)

- **Application Accounts (`app_users`):**
  - `PetDataSeeder` provisions `clinic_manager` (`ROLE_MANAGER`) and `clinic_reader` (`ROLE_READER`) on startup using `BCryptPasswordEncoder` when missing.
  - Override default local test passwords via environment variables `APP_SEED_MANAGER_PASSWORD` and `APP_SEED_READER_PASSWORD` (see [application.properties.example](../../application.properties.example)).
- **Restricted Runtime MySQL User (`vetclinic_app`):**
  - Instead of running the app as MySQL `root`, provision `'vetclinic_app'@'localhost'` with `SELECT, INSERT, UPDATE, DELETE` on `vetclinic_finals.*` only and run with `JPA_DDL_AUTO=validate` once schema objects are installed (see `INFOMAN1/week15/access_control.sql`).

---

## 2. API Contract Additions (Week 15)
- `GET /api/auth/csrf` → `200 OK` (`headerName`, `parameterName`, `token`)
- `POST /api/auth/login` → `200 OK` (`username`, `roles`) or `401 Unauthorized`
- `POST /api/auth/logout` → `200 OK` (requires `X-CSRF-TOKEN`)
- `GET /api/auth/me` → `200 OK` (`username`, `roles`) or `401 Unauthorized`
- All `/api/**` endpoints return JSON `401` (`Authentication required`) or `403` (`Access denied`) via `SecurityConfig`.

---

## 3. Verification Summary & Known Limitations
- `.\mvnw.cmd test` passed **`20/20`** tests (`SecurityIntegrationTests`: 2, `AppointmentApiIntegrationTests`: 6, `PetIntegrationTests`: 3, `RelationshipAndCapstoneTests`: 5, `TasktrackerApplicationTests`: 4).
- Live 8-scenario curl output saved in [`docs/week15/evidence/security_verification.txt`](evidence/security_verification.txt) (session cookie redacted).
- **Known Limitation:** `server.servlet.session.cookie.secure` defaults to `false` for local HTTP (`localhost:8080`) and must be set to `true` (`COOKIE_SECURE=true`) behind HTTPS in production.

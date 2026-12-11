# WEBDEV2 Week 15 — Security Test Scenarios (`SecurityIntegrationTests` + Live Verification)

**Student:** kian (2511051)  
**Test Suite:** `SecurityIntegrationTests.java` (`2/2` passing, `20/20` total suite passing)  
**Evidence File:** [`evidence/security_verification.txt`](evidence/security_verification.txt)

| # | Scenario | Identity / Role | CSRF Context | Request | HTTP Status | Observed UI / DB Result |
|---|---|---|---|---|---|---|
| 1 | Anonymous protected read denied | Anonymous | N/A | `GET /api/appointments` | `401` | JSON `ErrorResponse` (`Authentication required`); UI prompts sign-in |
| 2 | Valid login succeeds | `clinic_reader` (`ROLE_READER`) | Valid token from `/api/auth/csrf` | `POST /api/auth/login` | `200` | `HttpOnly` `JSESSIONID` set; CSRF token rotated; UI loads read-only view |
| 3 | Invalid password denied | `clinic_reader` (bad password) | Valid token | `POST /api/auth/login` | `401` | JSON `Invalid username or password`; no session created |
| 4 | Permitted role reads | `clinic_reader` (`ROLE_READER`) | Session cookie | `GET /api/appointments` | `200` | Returns paginated appointments (`totalElements: 3`) |
| 5 | Read-only role cannot mutate | `clinic_reader` (`ROLE_READER`) | Valid rotated CSRF token | `POST /api/appointments` | `403` | `ErrorResponse` (`Access denied`); MySQL row count unchanged (`assertEquals(countBefore, count)`) |
| 6 | Authorized manager can mutate | `clinic_manager` (`ROLE_MANAGER`) | Valid rotated CSRF token | `POST /api/appointments` | `201` | Appointment persisted in MySQL `appointments` table |
| 7 | Missing CSRF mutation denied | `clinic_manager` (`ROLE_MANAGER`) | Missing `X-CSRF-TOKEN` | `POST /api/appointments` | `403` | Rejected before controller (`Access denied`); DB unchanged |
| 8 | Logout invalidates session | `clinic_manager` → signed out | Valid CSRF on logout | `POST /api/auth/logout` then `GET /api/appointments` | `200` then `401` | Session invalidated; subsequent `GET` returns `401`; UI returns to login form |

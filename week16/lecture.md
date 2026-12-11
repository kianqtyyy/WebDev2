# WEBDEV2 Week 16 — F4: Lecture Analysis (Testing Strategy & Quality)

**Student:** kian (2511051)  
**Branch:** `week16` (branched from `week15`)

---

## 1. Test-Layer Choices & Limitations

| Test Layer | Class(es) | What It Proves | Limitation |
|---|---|---|---|
| **Service Unit Tests (Mockito)** | `ServiceBusinessRuleUnitTests` (4 tests) | Business rules (`availableSlots == 0`, duplicate booking guard, owner delete guard, `MAX_PAGE_SIZE = 100` cap) in milliseconds | Mocked repositories cannot prove SQL constraints, `SELECT ... FOR UPDATE`, or MySQL transaction rollback |
| **API & Security Integration Tests (MockMvc + Spring Security)** | `AppointmentApiIntegrationTests` (6), `SecurityIntegrationTests` (2), `PetIntegrationTests` (3), `TasktrackerApplicationTests` (4) | Request binding, `@Valid` `400` field errors, `404`/`409` JSON `ErrorResponse`, active `SecurityFilterChain`, `401` vs `403`, CSRF enforcement, and session invalidation | Runs inside `MockMvc` without a real browser DOM or viewport layout |
| **Real MySQL Transaction Integration Tests** | `MySqlTransactionIntegrationTests` (2 tests) | Crosses Spring `@Transactional` proxy against MySQL 8.0.46 (`vetclinic_week16_test`), proving multi-table commit and post-write rollback | Requires running MySQL 8.0 instance |
| **Browser Acceptance Tests (UAT)** | 8 executed browser cases on `http://localhost:8080/index.html` | End-to-end rendering, reload persistence, confirm dialogs, role-based UI, `375px` mobile layout, keyboard Tab+Enter navigation | Slower manual/automated UI cadence |

---

## 2. Avoiding Rollback-Test False Positives

If a JUnit test method is annotated with `@Transactional`, Spring's test framework wraps the entire test inside one outer transaction that rolls back at the end of the test. Calling a service method from inside that test transaction masks the real `@Transactional` proxy boundary: you cannot prove whether the production service committed or rolled back on its own, and an inner exception marks the outer test transaction rollback-only (`UnexpectedRollbackException`) or hides missing `@Transactional` annotations.

In `MySqlTransactionIntegrationTests`, neither `commitsVetSlotPetVisitAndAppointmentTogetherInMySql()` nor `rollsBackVetSlotAndPetVisitWhenAppointmentInsertFailsPostWrite()` carries `@Transactional`. Each invokes `appointmentService.bookAppointmentAtomic(...)` through the Spring proxy (`@WithMockUser` satisfies `@PreAuthorize`), allowing the service transaction to commit or roll back independently before re-querying `veterinarians`, `pet`, and `appointments` on fresh connections.

---

## 3. Diagnosed Defect & Configuration / Logging Decisions

- **Defect (`DEF-01`):** Browser UAT at `375x812` mobile viewport uncovered horizontal overflow widening `.card` containers to `553px` (clipping `Load Detail`, `Sign Out`, and `Refresh All`) because CSS Grid items default to `min-width: auto` around wide `<table>` elements. Fixed by adding `min-width: 0; max-width: 100%;` on `.layout`/`.card` and responsive `.controls` input sizing in `styles.css`, then re-verified cleanly at `375x812`.
- **Safe Logging & Configuration:** Tests connect to disposable `vetclinic_week16_test` via `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` env vars (never touching live/production data). Security logs record usernames and roles only; raw passwords, `JSESSIONID` cookies, CSRF tokens, and stack traces are never logged or returned in HTTP error bodies.

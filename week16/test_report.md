# WEBDEV2 Week 16 — Test Report

**Student:** kian (2511051)  
**Branch:** `week16`  
**Execution Date:** 2026-12-09  
**JDK / Maven / Database:** Java 17, Apache Maven (`.\mvnw.cmd test`), MySQL 8.0.46 (`127.0.0.1:3307/vetclinic_week16_test`)

---

## 1. Automated Test Execution Summary

**Command Run (after final CSS & JS fixes):**
```powershell
$env:DB_URL = "jdbc:mysql://127.0.0.1:3307/vetclinic_week16_test?useSSL=false&allowPublicKeyRetrieval=true"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = ""
.\mvnw.cmd test
```

**Overall Outcome:** `BUILD SUCCESS` — `Tests run: 26, Failures: 0, Errors: 0, Skipped: 0` (Full Surefire output captured in [`evidence/test_run_summary.txt`](evidence/test_run_summary.txt)).

| Test Class | Layer | Executed | Failures | Errors | Skipped | Time Elapsed |
|---|---|---|---|---|---|---|
| `ServiceBusinessRuleUnitTests` | Service Unit (Mockito) | 4 | 0 | 0 | 0 | 0.670 s |
| `AppointmentApiIntegrationTests` | API / Security / MySQL | 6 | 0 | 0 | 0 | 10.82 s |
| `SecurityIntegrationTests` | Spring Security / CSRF / RBAC | 2 | 0 | 0 | 0 | 0.408 s |
| `MySqlTransactionIntegrationTests` | Real MySQL Proxy Transaction | 2 | 0 | 0 | 0 | 0.149 s |
| `RelationshipAndCapstoneTests` | JPA Entity Relationships | 5 | 0 | 0 | 0 | 0.207 s |
| `PetIntegrationTests` | CRUD / Repository / Rollback | 3 | 0 | 0 | 0 | 0.198 s |
| `TasktrackerApplicationTests` | MVC & Context Smoke | 4 | 0 | 0 | 0 | 0.653 s |
| **Total** | | **26** | **0** | **0** | **0** | |

---

## 2. Transaction Commit & Rollback Boundary Verification

Executed via `MySqlTransactionIntegrationTests` (without `@Transactional` on the test methods so each repository/service call observes committed MySQL state across separate transactions):
- **Commit Path (`commitsVetSlotPetVisitAndAppointmentTogetherInMySql`):** Verified `Veterinarian.availableSlots` decrements (`-1`), `Pet.visitCount` increments (`+1`), and `Appointment` row persists atomically inside MySQL `vetclinic_week16_test`.
- **Rollback Path (`rollsBackVetSlotAndPetVisitWhenAppointmentInsertFailsPostWrite`):** Induced a duplicate `(pet_id, appointment_date)` constraint violation (`DataIntegrityViolationException`) after the service decremented vet slots and incremented pet visits; re-reading both parent rows in an independent database read confirmed both `availableSlots` and `visitCount` retained their pre-transaction values with zero partial persistence.

---

## 3. Browser Acceptance & Regression Summary

All **8 browser acceptance cases (`UAT-01` through `UAT-08`)** documented in [`test_matrix.md`](test_matrix.md) were executed against the running Spring Boot + MySQL 8.0.46 application on `http://localhost:8080/index.html`:
- Initial run passed `UAT-01`..`UAT-06` and caught two real UX defects (`DEF-01`: CSS Grid mobile overflow at `375x812`; `DEF-02`: stale error banners surviving logout/login).
- Both defects were repaired in [`styles.css`](../../src/main/resources/static/styles.css) and [`app.js`](../../src/main/resources/static/app.js), retested in the browser (`UAT-07`, `UAT-08`), and verified with a clean full Maven test run (`26/26` passing, `0` skipped).

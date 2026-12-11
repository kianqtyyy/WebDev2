# WEBDEV2 Week 17 — Release UAT & Restart Persistence Report

**Student:** kian (2511051)  
**Branch:** `week17`  
**Packaged Artifact:** `target/tasktracker-0.0.1-SNAPSHOT.jar` (`59646743` bytes, built via `.\mvnw.cmd clean verify`, `27/27` tests passing)  
**Target Environment:** Isolated release database `vetclinic_release_rehearsal` initialized from `schema.sql`, `seed.sql`, and `views.sql`, accessed via restricted MySQL user `'vetclinic_app'@'localhost'` (`SELECT, INSERT, UPDATE, DELETE` only) under `--spring.profiles.active=release` (`spring.jpa.hibernate.ddl-auto=validate`).

---

## Release UAT Scenarios (Full Output in [`evidence/release_rehearsal.txt`](evidence/release_rehearsal.txt))

| Case | Scenario | Expected Result | Observed Result | Status |
|---|---|---|---|---|
| `REL-01` | Public Health Probe (`GET /api/health`) | `200 OK` `{"status":"UP","database":"UP"}` without exposing secrets | `{"database":"UP","status":"UP"}` (`HTTP_CODE=200`) under `ddl-auto=validate` and `vetclinic_app` | PASS |
| `REL-02` | Anonymous Block & Manager Login | `GET /api/appointments` anonymous → `401`; manager login with CSRF → `200` | `401` JSON `ErrorResponse`; `clinic_manager` authenticated (`HTTP_CODE=200`) | PASS |
| `REL-03` | Atomic Booking + Reporting View (`POST /api/appointments/book`) | `201 Created`, vet slots decrement, `v_appointment_summary` updated | Created ID `4` (`HTTP_CODE=201`); `Dr. Elena Ramos` slots `5 → 4`; `v_appointment_summary` shows 4 rows | PASS |
| `REL-04` | Read-Only Role Enforcement (`clinic_reader`) | `GET` allowed; `POST /api/appointments` with valid CSRF → `403` | `clinic_reader` login `200`; `POST` blocked with `403` JSON `ErrorResponse` | PASS |
| `REL-05` | Pagination Cap & Filter (`size=999&status=SCHEDULED`) | Returned page `size` capped at `100` with matching filtered rows | Returned `size: 100`, `totalElements: 2` (`HTTP_CODE=200`) | PASS |
| `REL-06` | Conflict Rollback + JAR Stop/Restart Persistence | Duplicate booking → `409`, slots/visits unchanged; restart keeps ID `4` | `409 Conflict` (`available_slots=4`, `visit_count=1`); after JAR stop & restart, `GET /api/appointments` returns all 4 records | PASS |

# WEBDEV2 Week 13 — F1 Checkpoint

**Student:** kian (2511051)  
**WEBDEV2 Branch:** `week13` (`https://github.com/kianqtyyy/WebDev2/tree/week13`)  
**Related INFOMAN1 Folder:** `week13/` (`https://github.com/kianqtyyy/INFOMAN1/tree/main/week13`)

---

## 1. Recorded Environment Versions
- **JDK:** OpenJDK `17.0.21.1` (Temurin)
- **Spring Boot:** `4.1.1`
- **MySQL Server:** `8.0.46` (database `vetclinic_finals`)

---

## 2. Setup & Run Commands
1. Ensure MySQL 8.0 is running and create the database (`CREATE DATABASE IF NOT EXISTS vetclinic_finals;`).
2. Configure environment variables (or copy [application.properties.example](../../application.properties.example)):
   ```powershell
   $env:DB_URL = "jdbc:mysql://localhost:3306/vetclinic_finals?useSSL=false&allowPublicKeyRetrieval=true"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = ""
   ```
3. Run automated tests:
   ```powershell
   .\mvnw.cmd test
   ```
4. Start the application and open the vanilla JS frontend over HTTP:
   ```powershell
   .\mvnw.cmd spring-boot:run
   # Open http://localhost:8080/index.html
   ```

---

## 3. Requirements & Feature-to-Test Map

| ID | Requirement | Feature / File | Verification / Evidence |
|---|---|---|---|
| `REQ-01` | MySQL-backed domain schema with >= 3 related tables | `Owner`, `Pet`, `Veterinarian`, `Appointment`, `PetDataSeeder` | `docs/week13/evidence/verification_log.txt` (`SHOW TABLES;`, `SELECT` rows) |
| `REQ-02` | Paginated appointment list rendered via `fetch()` + `textContent` | `AppointmentController.listAppointments`, `static/app.js` (`loadAppointments`) | `AppointmentApiIntegrationTests`, `verification_log.txt` (`GET /api/appointments?page=0&size=5`) |
| `REQ-03` | Detail lookup by ID (`200 OK`) and missing ID (`404 Not Found`) | `AppointmentController.getAppointmentById`, `static/app.js` (`loadAppointmentDetail`) | `verification_log.txt` (`GET /api/appointments/1` → 200, `/99999` → 404) |
| `REQ-04` | Empty filter state rendered safely without error | `static/index.html` (`#status-filter`), `static/app.js` | `verification_log.txt` (`?status=CANCELLED` → `content: []`, `totalElements: 0`) |
| `REQ-05` | Related `Owners` and `Veterinarians` read via DTOs | `OwnerController`, `VetController`, `static/app.js` (`loadOwners`, `loadVets`) | `AppointmentApiIntegrationTests.staticFrontendAndVetsEndpointServeCleanly` |
| `REQ-06` | Scoped CORS policy without `no-cors` or wildcards | `WebConfig.java` | `verification_log.txt` (`OPTIONS` → `Access-Control-Allow-Origin: http://localhost:5500`) |

---

## 4. SQL / API / UI Cross-Check (Row #1)
- **MySQL (`vetclinic_finals.appointments`):** `id=1, pet_id=1, vet_id=1, appointment_date=2026-11-20, reason='Annual Vaccination', status='SCHEDULED'`
- **API (`GET /api/appointments/1`):** `{"id":1,"petId":1,"petName":"Buddy","vetId":1,"vetName":"Dr. Elena Ramos","appointmentDate":"2026-11-20","reason":"Annual Vaccination","status":"SCHEDULED"}`
- **Browser UI (`index.html`):** Displays ID `1`, Date `2026-11-20`, Pet `Buddy`, Veterinarian `Dr. Elena Ramos`, Reason `Annual Vaccination`, Status `SCHEDULED`.

---

## 5. Known Defects / Limitations (Week 13)
- Create/Edit/Delete forms and the atomic booking transaction are scheduled for **Week 14 (F2)**; Week 13 intentionally exposes a read-only browser interface.
- Authentication/CSRF protection is scheduled for **Week 15 (F3)**; Week 13 runs unauthenticated on localhost.

---

## 6. Evidence Paths
- [`docs/week13/evidence/verification_log.txt`](evidence/verification_log.txt) — Live HTTP `index.html`, `OPTIONS` CORS headers, paginated `GET`, detail `200`, empty filter `200 []`, `404` `ErrorResponse`, `/api/owners`, `/api/vets`, and MySQL `SELECT` cross-check.
- `.\mvnw.cmd test` passed **`16/16`** tests (`AppointmentApiIntegrationTests`: 4, `PetIntegrationTests`: 3, `RelationshipAndCapstoneTests`: 5, `TasktrackerApplicationTests`: 4).

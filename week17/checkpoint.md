# WEBDEV2 Week 17 — F5 Checkpoint & Week 18 Video Outline

**Student:** kian (2511051)  
**WEBDEV2 Branch:** `week17` (`https://github.com/kianqtyyy/WebDev2/tree/week17`)  
**Related INFOMAN1 Folder:** `week17/` (`https://github.com/kianqtyyy/INFOMAN1/tree/main/week17`)

---

## 1. Release Readiness Checklist
- Clean package build succeeds: `.\mvnw.cmd clean verify` (`27/27` tests passing, `0` failures, `0` skipped)
- Deliverable JAR built: `target/tasktracker-0.0.1-SNAPSHOT.jar` (`59646743` bytes)
- Schema & seed SQL separated from runtime (`schema.sql`, `seed.sql`, `views.sql`, `access_control.sql`)
- Release profile validated against fresh MySQL DB with `ddl-auto=validate` and least-privilege user `vetclinic_app`
- Safe public readiness probe (`GET /api/health`) verified
- All 6 release UAT scenarios + JAR stop/restart persistence verified in [`evidence/release_rehearsal.txt`](evidence/release_rehearsal.txt)

---

## 2. Week 18 Final Demonstration Outline
1. **Architecture & Schema Walkthrough:** Explain MySQL tables, `v_appointment_summary` view, `ddl-auto=validate`, and `vetclinic_app` least-privilege grants.
2. **Packaged Startup & Health Check:** Launch `java -jar target/tasktracker-0.0.1-SNAPSHOT.jar --spring.profiles.active=release` and verify `GET /api/health`.
3. **Security & Role-Based UI Flow:** Show anonymous `401`, `clinic_reader` read-only UI vs. `403` write block, and `clinic_manager` CRUD + CSRF protection.
4. **Atomic Transaction & Rollback:** Demonstrate `POST /api/appointments/book` updating both vet slots and pet visits, followed by `409 Conflict` rollback on duplicate booking and reload/restart persistence.
5. **Test Suite Summary:** Highlight `27/27` automated tests across Unit, Security/API, and MySQL Transaction layers.

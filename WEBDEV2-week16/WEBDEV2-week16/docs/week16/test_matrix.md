# WEBDEV2 Week 16 — Test Matrix

**Student:** kian (2511051)  
**Branch:** `week16`

## 1. Automated Unit, API/Security & MySQL Transaction Cases

| ID | Layer | Test Method | Expected Result | Actual Result |
|---|---|---|---|---|
| `UNIT-01` | Service Unit | `ServiceBusinessRuleUnitTests.rejectsBookingWhenVetHasNoAvailableSlots` | Throws `DataIntegrityViolationException`; `saveAndFlush` never called | PASS |
| `UNIT-02` | Service Unit | `ServiceBusinessRuleUnitTests.rejectsAppointmentCreateWhenPetAlreadyBookedOnDate` | Throws `DuplicateAppointmentException`; `save` never called | PASS |
| `UNIT-03` | Service Unit | `ServiceBusinessRuleUnitTests.rejectsDeletingOwnerWhoStillHasPets` | Throws `DataIntegrityViolationException`; `deleteById` never called | PASS |
| `UNIT-04` | Service Unit | `ServiceBusinessRuleUnitTests.capsAppointmentPageSizeAtMax100` | `Pageable.getPageSize()` capped at `100` for input `999` | PASS |
| `SEC-01` | API/Security | `SecurityIntegrationTests.allEightSecurityScenariosAreEnforced` (Anonymous) | `GET /api/appointments` → `401` JSON `ErrorResponse` | PASS |
| `SEC-02` | API/Security | `SecurityIntegrationTests.allEightSecurityScenariosAreEnforced` (`ROLE_READER` write) | `POST /api/appointments` with valid CSRF → `403`, DB unchanged | PASS |
| `SEC-03` | API/Security | `SecurityIntegrationTests.allEightSecurityScenariosAreEnforced` (`ROLE_MANAGER` write) | `POST /api/appointments` with valid CSRF → `201 Created` | PASS |
| `SEC-04` | API/Security | `AppointmentApiIntegrationTests.validationErrorsAndNotFoundReturnErrorResponseShape` | Invalid body → `400` with `errors` array; `/99999` → `404` | PASS |
| `SEC-05` | API/Security | `AppointmentApiIntegrationTests.atomicBookWorkflowCommitsAndRollsBackOnPostWriteConflict` | Duplicate booking → `409 Conflict` `ErrorResponse` | PASS |
| `TX-01` | MySQL Tx | `MySqlTransactionIntegrationTests.commitsVetSlotPetVisitAndAppointmentTogetherInMySql` | Vet slots `-1`, Pet visits `+1`, Appointment committed in MySQL | PASS |
| `TX-02` | MySQL Tx | `MySqlTransactionIntegrationTests.rollsBackVetSlotAndPetVisitWhenAppointmentInsertFailsPostWrite` | Duplicate insert throws `DataIntegrityViolationException`; vet slots & pet visits stay unchanged in MySQL | PASS |

---

## 2. Browser Acceptance Cases (Executed on `http://localhost:8080/index.html`)

| ID | Scenario | Action | Expected Result | Actual Result |
|---|---|---|---|---|
| `UAT-01` | Manager Login | Sign in as `clinic_manager` | Workspace & all 3 MySQL tables render | PASS |
| `UAT-02` | Detail & 404 | Click `Details` on `#1`, then lookup `99999` | Detail panel shows `Buddy`; `99999` shows `404` error banner | PASS |
| `UAT-03` | Invalid Form (`400`) | Submit empty Date + Reason `"x"` | `Validation failed` + field errors; inputs remain editable | PASS |
| `UAT-04` | Atomic Book + Reload | Book `Buddy` with `Dr. Elena Ramos` (`2026-12-26`) & reload | `201`; slots `5 → 4`; row & slots persist after reload | PASS |
| `UAT-05` | Update (`PATCH`) | Click `Complete (PATCH)` on `#4` & reload | Status updates to `COMPLETED` and persists after reload | PASS |
| `UAT-06` | Delete Policy (`409`) | Delete Owner `#1` (`Maria Santos`) | Confirm dialog → `409` (`Cannot delete owner ID 1...`); row retained | PASS |
| `UAT-07` | Logout & `ROLE_READER` | `Sign Out`, then sign in as `clinic_reader` | Stale banners cleared; manager forms/buttons hidden; read-only view active | PASS (after `DEF-02` fix) |
| `UAT-08` | Mobile `375x812` & Keyboard | Resize to `375x812`, `Tab` + `Enter` on `#lookup-id` | No page overflow clipping controls; `Tab`+`Enter` loads `#1` | PASS (after `DEF-01` fix) |

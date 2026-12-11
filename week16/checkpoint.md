# WEBDEV2 Week 16 — F4 Checkpoint

**Student:** kian (2511051)  
**WEBDEV2 Branch:** `week16` (`https://github.com/kianqtyyy/WebDev2/tree/week16`)  
**Related INFOMAN1 Folder:** `week16/` (`https://github.com/kianqtyyy/INFOMAN1/tree/main/week16`)

---

## 1. Feature-Complete Release Candidate Checklist
- Authenticated session login/logout (`BCryptPasswordEncoder`, `HttpOnly` cookie, CSRF token rotation)
- Two-resource CRUD (`Appointments` + `Owners`) + dynamic `Pets` & `Vets` selectors
- Atomic multi-record booking workflow (`POST /api/appointments/book` with `PESSIMISTIC_WRITE`)
- Pagination, sorting, status filtering, size cap (`100`), Bean Validation (`400`), `404`, and `409`
- Verified automated suite (`26/26` passing) + 8 executed browser acceptance cases

---

## 2. Safe Configuration & Shared MySQL Evidence
- Environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_SEED_MANAGER_PASSWORD`, `APP_SEED_READER_PASSWORD`) keep real credentials out of Git (`application.properties.example` lists placeholders).
- Shared MySQL verification (`EXPLAIN`, 12+ SQL integrity cases, `LEFT JOIN` report totals) lives in `INFOMAN1/week16/`.

---

## 3. Remaining Limitations
- Local verification runs over HTTP (`COOKIE_SECURE=false`); public HTTPS deployment requires `COOKIE_SECURE=true`.
- Standalone release packaging rehearsal (`./mvnw clean verify` + restricted `vetclinic_app` DB user) is completed in **Week 17 (F5)**.

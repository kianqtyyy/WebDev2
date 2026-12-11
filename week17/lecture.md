# WEBDEV2 Week 17 — Lecture Analysis (Release Packaging & Clean Rehearsal)

**Student:** kian (2511051)  
**Branch:** `week17`

---

## 1. Clean Packaging & Profile Separation
Development convenience settings (`ddl-auto=update`, `show-sql=true`, automatic seed creation, wildcard defaults) are isolated in `application.properties`, while production/release runs activate `--spring.profiles.active=release` ([`application-release.properties`](../../src/main/resources/application-release.properties)):
- **`spring.jpa.hibernate.ddl-auto=validate`:** Enforces that Hibernate verifies the exact schema created by DBA-managed [`schema.sql`](../../src/main/resources/db/schema.sql) instead of mutating tables at startup.
- **`app.seed.enabled=false`:** Ensures release startups do not recreate default development accounts unless an administrator explicitly runs an initial environment-configured bootstrap.
- **`show-sql=false` & SQL logger `WARN`:** Prevents verbose query dumps and sensitive parameters from cluttering runtime logs.

---

## 2. Database Account Principle of Least Privilege
The DBA executes `schema.sql`, `seed.sql`, `views.sql`, and `access_control.sql` using privileged credentials during setup. At runtime, the packaged JAR connects as `'vetclinic_app'@'localhost'` holding ONLY `SELECT, INSERT, UPDATE, DELETE` on the target schema (`GRANT USAGE` globally). Even if an unexpected bug occurred in the application tier, the database user cannot execute `DROP TABLE`, `ALTER TABLE`, or `GRANT` statements.

---

## 3. Safe Health Probe Design
[`HealthController`](../../src/main/java/com/example/tasktracker/controller/HealthController.java) exposes a lightweight public `GET /api/health` endpoint permitted in [`SecurityConfig`](../../src/main/java/com/example/tasktracker/security/SecurityConfig.java). Rather than exposing Spring Boot Actuator environment beans or JDBC connection strings, it executes `SELECT 1` via `JdbcTemplate` and returns only `{"status":"UP","database":"UP"}` (`200 OK`) or `{"status":"DOWN","database":"DOWN"}` (`503 Service Unavailable`).

---

## 4. Packaging & Persistence Verification
Packaging via `.\mvnw.cmd clean verify` runs the entire `27`-test suite before producing `target/tasktracker-0.0.1-SNAPSHOT.jar`. Stopping and restarting the standalone JAR against `vetclinic_release_rehearsal` confirmed durable MySQL persistence across process lifecycles without reliance on dev-mode auto-DDL or in-memory state.

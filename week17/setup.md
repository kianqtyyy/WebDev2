# WEBDEV2 Week 17 — Clean Setup & Release Packaging Guide

**Student:** kian (2511051)  
**Branch:** `week17`  
**Stack:** JDK 17, Spring Boot 4.1.1, MySQL 8.0.46, Vanilla HTML/CSS/JavaScript

---

## 1. Prerequisites
- JDK 17+ (`java -version`)
- MySQL Server 8.0+ running locally (default port `3306`, or `-P 3307` for isolated test runs)
- Included Maven Wrapper (`.\mvnw.cmd` on Windows, `./mvnw` on macOS/Linux)

---

## 2. Database Initialization (Fresh Empty Database)
Run as MySQL DBA against a clean target database (e.g., `vetclinic_finals`):

```sql
CREATE DATABASE vetclinic_finals CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

```powershell
Get-Content src\main\resources\db\schema.sql -Raw   | mysql -u root -p -D vetclinic_finals
Get-Content src\main\resources\db\seed.sql -Raw     | mysql -u root -p -D vetclinic_finals
Get-Content src\main\resources\db\views.sql -Raw    | mysql -u root -p -D vetclinic_finals
```

Create the restricted runtime application user (replace `CHANGE_ME_RUNTIME_PASSWORD` locally — never commit real credentials):
```powershell
Get-Content src\main\resources\db\access_control.sql -Raw | mysql -u root -p
```
The runtime user receives `SELECT, INSERT, UPDATE, DELETE` only — no `CREATE`, `ALTER`, or `DROP`.

---

## 3. Packaging the Standalone Artifact
```powershell
.\mvnw.cmd clean verify
```
Produces `target/tasktracker-0.0.1-SNAPSHOT.jar` (`27/27` automated tests passing).

---

## 4. Environment Configuration & Running the Release JAR
Never store real passwords in tracked property files. Export runtime environment variables (see [`application.properties.example`](../../application.properties.example)):

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/vetclinic_finals?useSSL=false&allowPublicKeyRetrieval=true"
$env:DB_USERNAME = "vetclinic_app"
$env:DB_PASSWORD = "<your-local-runtime-password>"
$env:COOKIE_SECURE = "false"   # Set true when terminating TLS/HTTPS
```

1. **First-time local user bootstrap** (provisions `clinic_manager` and `clinic_reader` BCrypt hashes from env vars into `app_users` without SQL schema privileges):
   ```powershell
   $env:APP_SEED_ENABLED = "true"
   $env:APP_SEED_MANAGER_PASSWORD = "<your-local-manager-password>"
   $env:APP_SEED_READER_PASSWORD = "<your-local-reader-password>"
   java -jar target\tasktracker-0.0.1-SNAPSHOT.jar --spring.profiles.active=release
   ```
2. **Standard release startup** (`ddl-auto=validate`, `show-sql=false`, `app.seed.enabled=false`):
   ```powershell
   $env:APP_SEED_ENABLED = "false"
   java -jar target\tasktracker-0.0.1-SNAPSHOT.jar --spring.profiles.active=release
   ```

Verify readiness at `http://localhost:8080/api/health` (`{"status":"UP","database":"UP"}`) and open `http://localhost:8080/index.html`.

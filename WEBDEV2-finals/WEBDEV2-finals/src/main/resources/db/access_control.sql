-- Least-privilege runtime MySQL account setup (run as DBA after schema.sql)
-- Replace CHANGE_ME_RUNTIME_PASSWORD and target database name locally; never commit real passwords.

CREATE USER IF NOT EXISTS 'vetclinic_app'@'localhost'
    IDENTIFIED BY 'CHANGE_ME_RUNTIME_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE
    ON vetclinic_finals.*
    TO 'vetclinic_app'@'localhost';

FLUSH PRIVILEGES;

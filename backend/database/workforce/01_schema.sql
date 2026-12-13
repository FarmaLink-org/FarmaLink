-- Base de datos: farmalink_workforce (microservicio workforce)
-- Empleados y cupos. company_id referencia lógicamente a farmalink_agreement.company (SIN FK entre bases).
CREATE TABLE IF NOT EXISTS employee (
  id             VARCHAR(20) PRIMARY KEY,
  company_id     VARCHAR(36) NOT NULL,   -- UUID de Organization (tenantId del JWT) o código demo
  name           VARCHAR(140) NOT NULL,
  department     VARCHAR(80)  NOT NULL,
  position       VARCHAR(100),
  quota          NUMERIC(10,2) NOT NULL CHECK (quota >= 0),
  reserved_quota NUMERIC(10,2) NOT NULL DEFAULT 0.00 CHECK (reserved_quota >= 0),
  status         VARCHAR(24) NOT NULL CHECK (status IN ('ACTIVE','OFFBOARDED_PENDING','OFFBOARDED_SETTLED')),
  offboarded_at  DATE,
  CHECK (reserved_quota <= quota)
);
CREATE TABLE IF NOT EXISTS processed_message (
  message_id   VARCHAR(64) PRIMARY KEY,
  event_type   VARCHAR(80) NOT NULL,
  processed_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE IF NOT EXISTS outbox_event (
  id           VARCHAR(36) PRIMARY KEY,
  aggregate_id VARCHAR(20) NOT NULL,
  type         VARCHAR(80) NOT NULL,
  payload      TEXT NOT NULL,
  created_at   TIMESTAMPTZ NOT NULL,
  processed_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS ix_employee_company ON employee(company_id, status);
CREATE INDEX IF NOT EXISTS ix_wf_outbox_pending ON outbox_event(created_at) WHERE processed_at IS NULL;
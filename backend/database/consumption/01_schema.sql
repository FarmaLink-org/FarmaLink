-- Base de datos: farmalink_consumption (microservicio consumption)
CREATE TABLE IF NOT EXISTS consumption (
  id            VARCHAR(20) PRIMARY KEY,
  company_id    VARCHAR(36) NOT NULL,   -- UUID de Organization (tenantId del JWT) o código demo
  pharmacy_id   VARCHAR(36) NOT NULL,   -- UUID de Organization (tenantId del JWT) o código demo
  branch_id     VARCHAR(20) NOT NULL,
  employee_id   VARCHAR(20) NOT NULL,
  total         NUMERIC(10,2) NOT NULL CHECK (total > 0),
  occurred_at   TIMESTAMPTZ NOT NULL,
  period        CHAR(7) NOT NULL,              -- YYYY-MM
  status        VARCHAR(16) NOT NULL CHECK (status IN ('PENDING','CONFIRMED','REJECTED','VALIDATED','VOIDED')),
  registered_by VARCHAR(120),
  void_reason   TEXT
);
CREATE TABLE IF NOT EXISTS consumption_item (
  id             BIGSERIAL PRIMARY KEY,
  consumption_id VARCHAR(20) NOT NULL REFERENCES consumption(id) ON DELETE CASCADE,
  product_id     VARCHAR(20) NOT NULL,
  name           VARCHAR(160) NOT NULL,
  category       VARCHAR(60) NOT NULL,
  qty            INTEGER NOT NULL CHECK (qty > 0),
  unit_price     NUMERIC(10,2) NOT NULL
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
CREATE TABLE IF NOT EXISTS consumption_summary (
  id              BIGSERIAL PRIMARY KEY,
  employee_id     VARCHAR(20) NOT NULL,
  period          CHAR(7) NOT NULL,
  confirmed_total NUMERIC(12,2) NOT NULL DEFAULT 0.00,
  updated_at      TIMESTAMPTZ NOT NULL,
  CONSTRAINT uq_consumption_summary_employee_period UNIQUE (employee_id, period)
);
CREATE INDEX IF NOT EXISTS ix_cons_company_period ON consumption(company_id, period);
CREATE INDEX IF NOT EXISTS ix_cons_pharmacy_period ON consumption(pharmacy_id, period);
CREATE INDEX IF NOT EXISTS ix_cons_employee ON consumption(employee_id, period);
CREATE INDEX IF NOT EXISTS ix_outbox_pending ON outbox_event(created_at) WHERE processed_at IS NULL;
CREATE INDEX IF NOT EXISTS ix_cons_summary_employee_period ON consumption_summary(employee_id, period);
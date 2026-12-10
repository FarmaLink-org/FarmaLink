-- Base de datos: farmalink_reconciliation (microservicio reconciliation)
CREATE TABLE IF NOT EXISTS reconciliation (
  id             VARCHAR(40) PRIMARY KEY,
  company_id     VARCHAR(20) NOT NULL,
  period         CHAR(7) NOT NULL,
  status         VARCHAR(10) NOT NULL CHECK (status IN ('DRAFT','APPROVED')),
  approved_by    VARCHAR(120),
  approved_at    TIMESTAMPTZ,
  total_deducted NUMERIC(12,2),
  tickets_count  INTEGER,
  UNIQUE (company_id, period)
);
-- Agregados históricos por convenio y mes (para tendencias; se alimenta por eventos de consumption)
CREATE TABLE IF NOT EXISTS monthly_history (
  company_id  VARCHAR(20) NOT NULL,
  pharmacy_id VARCHAR(20) NOT NULL,
  period      CHAR(7) NOT NULL,
  consumed    NUMERIC(12,2) NOT NULL,
  tickets     INTEGER NOT NULL,
  PRIMARY KEY (company_id, pharmacy_id, period)
);

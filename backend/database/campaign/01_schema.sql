-- Base de datos: farmalink_campaign (microservicio campaign)
CREATE TABLE IF NOT EXISTS campaign (
  id               VARCHAR(20) PRIMARY KEY,
  name             VARCHAR(160) NOT NULL,
  description      TEXT,
  company_id       VARCHAR(20) NOT NULL,
  pharmacy_id      VARCHAR(20) NOT NULL,
  proposed_by      VARCHAR(10) NOT NULL CHECK (proposed_by IN ('COMPANY','PHARMACY')),
  start_date       DATE NOT NULL,
  end_date         DATE NOT NULL,
  benefit_rule     VARCHAR(240) NOT NULL,
  category         VARCHAR(60) NOT NULL,
  bonus_quota      NUMERIC(10,2) NOT NULL CHECK (bonus_quota > 0),
  company_approved BOOLEAN NOT NULL DEFAULT FALSE,
  pharmacy_approved BOOLEAN NOT NULL DEFAULT FALSE,
  status           VARCHAR(20) NOT NULL CHECK (status IN ('PENDING_APPROVAL','ACTIVE','REJECTED','CLOSED')),
  closed_at        DATE,
  CHECK (end_date >= start_date)
);
CREATE INDEX IF NOT EXISTS ix_campaign_company ON campaign(company_id, status);

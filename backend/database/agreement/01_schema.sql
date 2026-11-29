-- Base de datos: farmalink_agreement  (microservicio agreement)
-- Empresas, farmacias, sucursales y convenios. PostgreSQL 14+
CREATE TABLE IF NOT EXISTS company (
  id            VARCHAR(20) PRIMARY KEY,
  name          VARCHAR(160) NOT NULL,
  ruc           VARCHAR(13)  NOT NULL UNIQUE,
  sector        VARCHAR(80),
  contact_name  VARCHAR(120),
  contact_email VARCHAR(160)
);
CREATE TABLE IF NOT EXISTS pharmacy (
  id            VARCHAR(20) PRIMARY KEY,
  name          VARCHAR(160) NOT NULL,
  ruc           VARCHAR(13)  NOT NULL UNIQUE,
  contact_name  VARCHAR(120),
  contact_email VARCHAR(160)
);
CREATE TABLE IF NOT EXISTS branch (
  id          VARCHAR(20) PRIMARY KEY,
  pharmacy_id VARCHAR(20) NOT NULL REFERENCES pharmacy(id),
  name        VARCHAR(120) NOT NULL,
  city        VARCHAR(80)  NOT NULL,
  address     VARCHAR(200),
  active      BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS agreement (
  id             VARCHAR(20) PRIMARY KEY,
  company_id     VARCHAR(20) NOT NULL REFERENCES company(id),
  pharmacy_id    VARCHAR(20) NOT NULL REFERENCES pharmacy(id),
  default_quota  NUMERIC(10,2) NOT NULL CHECK (default_quota > 0),
  start_date     DATE NOT NULL,
  end_date       DATE NOT NULL,
  status         VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','PENDING_REVIEW','SUSPENDED','EXPIRED')),
  notes          TEXT,
  CHECK (end_date > start_date)
);
-- Un solo convenio vigente o en revisión por par empresa-farmacia
CREATE UNIQUE INDEX IF NOT EXISTS ux_agreement_pair_open ON agreement(company_id, pharmacy_id) WHERE status IN ('ACTIVE','PENDING_REVIEW');
CREATE INDEX IF NOT EXISTS ix_branch_pharmacy ON branch(pharmacy_id);

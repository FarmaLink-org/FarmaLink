-- Base de datos: farmalink_workforce (microservicio workforce)
-- Empleados y cupos. company_id referencia lógicamente a farmalink_agreement.company (SIN FK entre bases).
CREATE TABLE IF NOT EXISTS employee (
  id            VARCHAR(20) PRIMARY KEY,
  company_id    VARCHAR(20) NOT NULL,
  name          VARCHAR(140) NOT NULL,
  department    VARCHAR(80)  NOT NULL,
  position      VARCHAR(100),
  quota         NUMERIC(10,2) NOT NULL CHECK (quota >= 0),
  status        VARCHAR(24) NOT NULL CHECK (status IN ('ACTIVE','OFFBOARDED_PENDING','OFFBOARDED_SETTLED')),
  offboarded_at DATE
);
CREATE INDEX IF NOT EXISTS ix_employee_company ON employee(company_id, status);

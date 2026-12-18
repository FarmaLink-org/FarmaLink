-- Semilla de DESARROLLO/DEMO generada desde src/mocks/seed.ts (período 2026-11). No usar en producción.
-- company_id / pharmacy_id usan los UUID de database/organization (COMP-001 y COMP-002 = andinacorporativa y logivalle;
-- PHARM-001 y PHARM-003 = saludcentral y farmanorte) para que coincidan con el claim organizationId del JWT.
BEGIN;
INSERT INTO employee (id, company_id, name, department, position, quota, status, offboarded_at) VALUES
  ('EMP-101', '55555555-5555-5555-5555-555555555501', 'Camila Paredes', 'Operaciones', 'Analista de operaciones', 150, 'ACTIVE', NULL),
  ('EMP-102', '55555555-5555-5555-5555-555555555501', 'Diego Mendoza', 'Logística', 'Coordinador logístico', 150, 'OFFBOARDED_PENDING', '2026-11-27'),
  ('EMP-103', '55555555-5555-5555-5555-555555555501', 'Andrea Villacís', 'Finanzas', 'Contadora', 150, 'ACTIVE', NULL),
  ('EMP-104', '55555555-5555-5555-5555-555555555501', 'Javier Rosero', 'Tecnología', 'Desarrollador', 150, 'ACTIVE', NULL),
  ('EMP-105', '55555555-5555-5555-5555-555555555501', 'Paola Játiva', 'Talento Humano', 'Analista de nómina', 150, 'ACTIVE', NULL),
  ('EMP-106', '55555555-5555-5555-5555-555555555501', 'Santiago Ayala', 'Ventas', 'Ejecutivo comercial', 150, 'ACTIVE', NULL),
  ('EMP-107', '55555555-5555-5555-5555-555555555501', 'Mónica Chiliquinga', 'Operaciones', 'Supervisora', 150, 'ACTIVE', NULL),
  ('EMP-108', '55555555-5555-5555-5555-555555555501', 'Esteban Cevallos', 'Logística', 'Bodeguero', 150, 'ACTIVE', NULL),
  ('EMP-109', '55555555-5555-5555-5555-555555555501', 'Gabriela Montalvo', 'Finanzas', 'Tesorera', 150, 'ACTIVE', NULL),
  ('EMP-110', '55555555-5555-5555-5555-555555555501', 'Ricardo Tapia', 'Tecnología', 'Soporte técnico', 150, 'ACTIVE', NULL),
  ('EMP-111', '55555555-5555-5555-5555-555555555501', 'Fernanda Lasso', 'Ventas', 'Jefa de ventas', 150, 'ACTIVE', NULL),
  ('EMP-112', '55555555-5555-5555-5555-555555555501', 'Luis Almeida', 'Operaciones', 'Operador', 150, 'OFFBOARDED_PENDING', '2026-11-27'),
  ('EMP-113', '55555555-5555-5555-5555-555555555501', 'Karla Benítez', 'Talento Humano', 'Asistente', 150, 'ACTIVE', NULL),
  ('EMP-114', '55555555-5555-5555-5555-555555555501', 'Marco Salazar', 'Ventas', 'Ejecutivo comercial', 150, 'OFFBOARDED_SETTLED', '2026-10-19'),
  ('EMP-201', '55555555-5555-5555-5555-555555555502', 'Natalia Cabezas', 'Despachos', 'Coordinadora', 120, 'ACTIVE', NULL),
  ('EMP-202', '55555555-5555-5555-5555-555555555502', 'Óscar Terán', 'Flota', 'Jefe de flota', 120, 'ACTIVE', NULL),
  ('EMP-203', '55555555-5555-5555-5555-555555555502', 'Pamela Rueda', 'Administración', 'Asistente', 120, 'ACTIVE', NULL),
  ('EMP-204', '55555555-5555-5555-5555-555555555502', 'Fabián Cruz', 'Despachos', 'Operador', 120, 'ACTIVE', NULL),
  ('EMP-301', 'COMP-003', 'Rocío Guamán', 'Producción', 'Operaria', 90, 'ACTIVE', NULL),
  ('EMP-302', 'COMP-003', 'Henry Toapanta', 'Producción', 'Jefe de línea', 90, 'ACTIVE', NULL),
  ('EMP-303', 'COMP-003', 'Silvia Cando', 'Diseño', 'Diseñadora', 90, 'ACTIVE', NULL),
  ('EMP-304', 'COMP-003', 'Wilson Quishpe', 'Mantenimiento', 'Técnico', 90, 'ACTIVE', NULL),
  ('EMP-305', 'COMP-003', 'Daniela Yánez', 'Administración', 'Analista', 90, 'ACTIVE', NULL),
  ('EMP-306', 'COMP-003', 'Byron Molina', 'Calidad', 'Inspector', 90, 'ACTIVE', NULL),
  ('EMP-401', 'COMP-004', 'Jonathan Peña', 'Obras', 'Residente', 80, 'ACTIVE', NULL),
  ('EMP-402', 'COMP-004', 'Alexandra Mora', 'Administración', 'Secretaria', 80, 'ACTIVE', NULL),
  ('EMP-403', 'COMP-004', 'Cristian Vera', 'Obras', 'Maestro de obra', 80, 'ACTIVE', NULL);
COMMIT;

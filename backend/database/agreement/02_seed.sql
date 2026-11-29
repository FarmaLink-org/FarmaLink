-- Semilla de DESARROLLO/DEMO generada desde src/mocks/seed.ts (período 2026-11). No usar en producción.
BEGIN;
INSERT INTO company (id, name, ruc, sector, contact_name, contact_email) VALUES
  ('COMP-001', 'Andina Corporativa S.A.', '1790012345001', 'Servicios corporativos', 'Carlos Zambrano', 'rrhh@empresa.local'),
  ('COMP-002', 'Logística del Valle Cía. Ltda.', '1791234567001', 'Logística y transporte', 'Mariela Fuentes', 'talento@logvalle.example'),
  ('COMP-003', 'Textiles Pichincha S.A.', '1792345678001', 'Manufactura', 'Iván Corral', 'nomina@textilespichincha.example'),
  ('COMP-004', 'Constructora Cumbre S.A.', '1793456789001', 'Construcción', 'Ana Belén Ruiz', 'rrhh@cumbre.example');
INSERT INTO pharmacy (id, name, ruc, contact_name, contact_email) VALUES
  ('PHARM-001', 'Boticas Salud Central', '1790987654001', 'Valeria Andrade', 'farmacia@farmalink.local'),
  ('PHARM-002', 'Farmacia Cruz Verde Norte', '1791876543001', 'Héctor Pinto', 'convenios@cruzverdenorte.example'),
  ('PHARM-003', 'Farmacias Vida Sana', '1792765432001', 'Lorena Vásquez', 'corporativo@vidasana.example');
INSERT INTO branch (id, pharmacy_id, name, city, address, active) VALUES
  ('BR-001', 'PHARM-001', 'Sucursal Centro #1', 'Quito', 'Av. Amazonas N24-15 y Colón', TRUE),
  ('BR-002', 'PHARM-001', 'Sucursal Norte #2', 'Quito', 'Av. de los Shyris N35-20', TRUE),
  ('BR-003', 'PHARM-001', 'Sucursal Sur #3', 'Quito', 'Av. Maldonado S12-45', TRUE),
  ('BR-004', 'PHARM-001', 'Sucursal Valle #4', 'Sangolquí', 'Av. General Enríquez 512', TRUE),
  ('BR-005', 'PHARM-002', 'Norte Principal', 'Quito', 'Av. Eloy Alfaro N40-12', TRUE),
  ('BR-006', 'PHARM-002', 'La Carolina', 'Quito', 'Av. Naciones Unidas E10-44', TRUE),
  ('BR-007', 'PHARM-002', 'Cumbayá', 'Quito', 'Av. Interoceánica km 12', TRUE),
  ('BR-008', 'PHARM-003', 'La Mariscal', 'Quito', 'Calle Reina Victoria N23-30', TRUE),
  ('BR-009', 'PHARM-003', 'Los Chillos', 'Sangolquí', 'Av. Ilaló 220', TRUE);
INSERT INTO agreement (id, company_id, pharmacy_id, default_quota, start_date, end_date, status, notes) VALUES
  ('CONV-001', 'COMP-001', 'PHARM-001', 150, '2026-01-01', '2026-12-31', 'ACTIVE', 'Convenio principal con descuento por rol de pagos.'),
  ('CONV-002', 'COMP-002', 'PHARM-002', 120, '2026-01-01', '2026-12-31', 'PENDING_REVIEW', 'Pendiente de revisión legal y carga de nómina.'),
  ('CONV-003', 'COMP-001', 'PHARM-003', 100, '2026-01-01', '2026-12-31', 'ACTIVE', 'Cobertura complementaria en Los Chillos y La Mariscal.'),
  ('CONV-004', 'COMP-003', 'PHARM-001', 90, '2026-01-01', '2026-12-31', 'ACTIVE', 'Incluye campañas de salud ocupacional.'),
  ('CONV-005', 'COMP-004', 'PHARM-002', 80, '2026-01-01', '2026-12-31', 'SUSPENDED', 'Suspendido por mora en la conciliación del trimestre anterior.');
COMMIT;

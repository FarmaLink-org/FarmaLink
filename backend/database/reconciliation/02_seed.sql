-- Semilla de DESARROLLO/DEMO generada desde src/mocks/seed.ts (período 2026-11). No usar en producción.
BEGIN;
INSERT INTO reconciliation (id, company_id, period, status, approved_by, approved_at, total_deducted, tickets_count) VALUES
  ('REC-0001', 'COMP-001', '2026-10', 'APPROVED', 'Carlos Zambrano', '2026-11-03T10:00:00.000Z', 1667.44, 76),
  ('REC-0002', 'COMP-001', '2026-09', 'APPROVED', 'Carlos Zambrano', '2026-10-03T10:00:00.000Z', 1619.31, 74),
  ('REC-0003', 'COMP-001', '2026-08', 'APPROVED', 'Carlos Zambrano', '2026-09-03T10:00:00.000Z', 1613.16, 73),
  ('REC-0004', 'COMP-001', '2026-07', 'APPROVED', 'Carlos Zambrano', '2026-08-03T10:00:00.000Z', 1474.53, 67),
  ('REC-0005', 'COMP-001', '2026-06', 'APPROVED', 'Carlos Zambrano', '2026-07-03T10:00:00.000Z', 1459.19, 67),
  ('REC-0006', 'COMP-001', '2026-11', 'DRAFT', NULL, NULL, NULL, NULL),
  ('REC-0007', 'COMP-003', '2026-10', 'APPROVED', 'Iván Corral', '2026-11-03T10:00:00.000Z', 370.61, 17),
  ('REC-0008', 'COMP-003', '2026-09', 'APPROVED', 'Iván Corral', '2026-10-03T10:00:00.000Z', 231.52, 11),
  ('REC-0009', 'COMP-003', '2026-08', 'APPROVED', 'Iván Corral', '2026-09-03T10:00:00.000Z', 381.47, 17),
  ('REC-0010', 'COMP-003', '2026-07', 'APPROVED', 'Iván Corral', '2026-08-03T10:00:00.000Z', 326.5, 15),
  ('REC-0011', 'COMP-003', '2026-06', 'APPROVED', 'Iván Corral', '2026-07-03T10:00:00.000Z', 323.28, 15),
  ('REC-0012', 'COMP-003', '2026-11', 'DRAFT', NULL, NULL, NULL, NULL),
  ('REC-0013', 'COMP-004', '2026-08', 'APPROVED', 'Ana Belén Ruiz', '2026-09-03T10:00:00.000Z', 153.9, 7),
  ('REC-0014', 'COMP-004', '2026-07', 'APPROVED', 'Ana Belén Ruiz', '2026-08-03T10:00:00.000Z', 151.94, 7),
  ('REC-0015', 'COMP-004', '2026-06', 'APPROVED', 'Ana Belén Ruiz', '2026-07-03T10:00:00.000Z', 130.53, 6),
  ('REC-0016', 'COMP-004', '2026-11', 'DRAFT', NULL, NULL, NULL, NULL);
INSERT INTO monthly_history (company_id, pharmacy_id, period, consumed, tickets) VALUES
  ('COMP-001', 'PHARM-001', '2026-10', 1158.56, 53),
  ('COMP-001', 'PHARM-001', '2026-09', 860.11, 39),
  ('COMP-001', 'PHARM-001', '2026-08', 953.07, 43),
  ('COMP-001', 'PHARM-001', '2026-07', 823.84, 37),
  ('COMP-001', 'PHARM-001', '2026-06', 982.36, 45),
  ('COMP-001', 'PHARM-003', '2026-10', 508.88, 23),
  ('COMP-001', 'PHARM-003', '2026-09', 759.2, 35),
  ('COMP-001', 'PHARM-003', '2026-08', 660.09, 30),
  ('COMP-001', 'PHARM-003', '2026-07', 650.69, 30),
  ('COMP-001', 'PHARM-003', '2026-06', 476.83, 22),
  ('COMP-003', 'PHARM-001', '2026-10', 370.61, 17),
  ('COMP-003', 'PHARM-001', '2026-09', 231.52, 11),
  ('COMP-003', 'PHARM-001', '2026-08', 381.47, 17),
  ('COMP-003', 'PHARM-001', '2026-07', 326.5, 15),
  ('COMP-003', 'PHARM-001', '2026-06', 323.28, 15),
  ('COMP-004', 'PHARM-002', '2026-08', 153.9, 7),
  ('COMP-004', 'PHARM-002', '2026-07', 151.94, 7),
  ('COMP-004', 'PHARM-002', '2026-06', 130.53, 6);
COMMIT;

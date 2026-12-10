-- Semilla de DESARROLLO/DEMO generada desde src/mocks/seed.ts (período 2026-11). No usar en producción.
BEGIN;
INSERT INTO campaign (id, name, description, company_id, pharmacy_id, proposed_by, start_date, end_date, benefit_rule, category, bonus_quota, company_approved, pharmacy_approved, status, closed_at) VALUES
  ('CMP-2026-01', 'Prevención respiratoria y vitaminas', 'Refuerzo de defensas para el personal durante la temporada de frío.', 'COMP-001', 'PHARM-001', 'COMPANY', '2026-11-01', '2026-11-30', '+$30 de cupo adicional en la categoría Vitaminas', 'Vitaminas', 30, TRUE, TRUE, 'ACTIVE', NULL),
  ('CMP-2026-02', 'Chequeo preventivo cardiometabólico', 'Acceso a tensiómetros y glucómetros con cupo adicional para el personal operativo.', 'COMP-003', 'PHARM-001', 'PHARMACY', '2026-12-01', '2026-12-28', '+$20 de cupo adicional en la categoría Dispositivos', 'Dispositivos', 20, FALSE, TRUE, 'PENDING_APPROVAL', NULL),
  ('CMP-2026-03', 'Cuidado de la piel y protección solar', 'Beneficio en dermocosmética para el equipo comercial en trabajo de campo.', 'COMP-001', 'PHARM-003', 'COMPANY', '2026-12-01', '2026-12-30', '+$15 de cupo adicional en la categoría Dermocosmética', 'Dermocosmética', 15, TRUE, FALSE, 'PENDING_APPROVAL', NULL),
  ('CMP-2026-00', 'Jornada de vacunación antigripal', 'Campaña concluida del trimestre anterior.', 'COMP-001', 'PHARM-001', 'PHARMACY', '2026-09-01', '2026-09-28', '+$25 de cupo adicional en la categoría Respiratorio', 'Respiratorio', 25, TRUE, TRUE, 'CLOSED', '2026-10-01');
COMMIT;

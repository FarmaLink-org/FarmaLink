INSERT INTO organization.companies (id, tax_id, legal_name, trade_name, active) VALUES
    ('55555555-5555-5555-5555-555555555501', '1790012345001', 'Corporación Andina de Servicios S.A.', 'Andina Corporativa', TRUE),
    ('55555555-5555-5555-5555-555555555502', '1790098765001', 'Logística y Distribución del Valle Cía. Ltda.', 'LogiValle', TRUE)
ON CONFLICT (tax_id) DO NOTHING;

INSERT INTO organization.pharmacies (id, tax_id, legal_name, trade_name, active) VALUES
    ('44444444-4444-4444-4444-444444444401', '1791122334001', 'Red Farmacéutica Salud Integral S.A.', 'Boticas Salud Central', TRUE),
    ('44444444-4444-4444-4444-444444444402', '1791155667001', 'Farmacias del Norte y Bienestar S.A.', 'FarmaNorte', TRUE)
ON CONFLICT (tax_id) DO NOTHING;

INSERT INTO organization.branches (id, owner_type, owner_id, name, city, address, active) VALUES
    ('66666666-6666-6666-6666-666666666601', 'PHARMACY', '44444444-4444-4444-4444-444444444401', 'Matriz Quito Centro', 'Quito', 'Av. Amazonas N24-120 y Colón', TRUE),
    ('66666666-6666-6666-6666-666666666602', 'PHARMACY', '44444444-4444-4444-4444-444444444402', 'Sucursal Norte La Carolina', 'Quito', 'Av. Naciones Unidas E4-85 y Shyris', TRUE),
    ('66666666-6666-6666-6666-666666666603', 'COMPANY', '55555555-5555-5555-5555-555555555501', 'Oficina Principal Nómina', 'Quito', 'Av. República de El Salvador N35-14', TRUE),
    ('66666666-6666-6666-6666-666666666604', 'COMPANY', '55555555-5555-5555-5555-555555555502', 'Planta Operativa Sur', 'Quito', 'Av. Maldonado S12-45', TRUE)
ON CONFLICT (id) DO NOTHING;

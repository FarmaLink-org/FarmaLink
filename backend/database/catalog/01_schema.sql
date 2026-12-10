-- Base de datos: farmalink_catalog (microservicio catalog)
CREATE TABLE IF NOT EXISTS product (
  id                    VARCHAR(20) PRIMARY KEY,
  pharmacy_id           VARCHAR(20) NOT NULL,
  sku                   VARCHAR(20) NOT NULL,
  name                  VARCHAR(160) NOT NULL,
  category              VARCHAR(60) NOT NULL,
  price                 NUMERIC(10,2) NOT NULL CHECK (price > 0),
  stock                 INTEGER NOT NULL CHECK (stock >= 0),
  requires_prescription BOOLEAN NOT NULL DEFAULT FALSE,
  active                BOOLEAN NOT NULL DEFAULT TRUE,
  UNIQUE (pharmacy_id, sku)
);
CREATE INDEX IF NOT EXISTS ix_product_pharmacy ON product(pharmacy_id, category);

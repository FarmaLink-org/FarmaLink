#!/bin/bash
set -e
for s in agreement workforce catalog consumption reconciliation campaign; do
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE farmalink_$s;"
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "farmalink_$s" -f "/seed/$s/01_schema.sql" -f "/seed/$s/02_seed.sql"
done

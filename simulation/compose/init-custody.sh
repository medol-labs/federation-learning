#!/bin/sh
# Run by the postgres image during initialization of an empty data volume.
(
set -eu
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres <<'SQL'
\getenv custody_password SIM_CUSTODY_DB_PASSWORD
CREATE ROLE fl_custody LOGIN PASSWORD :'custody_password';
CREATE DATABASE fl_custody OWNER fl_custody;
REVOKE CONNECT ON DATABASE fl_custody FROM PUBLIC;
SQL
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d fl_custody <<'SQL'
SET ROLE fl_custody;
\i /opt/custody-schema.sql
SQL
)

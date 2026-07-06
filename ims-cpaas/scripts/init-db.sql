SELECT 'CREATE DATABASE sms_service'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sms_service')\gexec

SELECT 'CREATE DATABASE tcpaas_voice'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'tcpaas_voice')\gexec

SELECT 'CREATE DATABASE number_service'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'number_service')\gexec

DO $$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'sms_user') THEN
    CREATE ROLE sms_user WITH LOGIN PASSWORD 'sms_pass';
  END IF;
  IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'tcpaas') THEN
    CREATE ROLE tcpaas WITH LOGIN PASSWORD 'tcpaas123';
  END IF;
  IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'number_user') THEN
    CREATE ROLE number_user WITH LOGIN PASSWORD 'number_pass';
  END IF;
END
$$;

GRANT ALL PRIVILEGES ON DATABASE sms_service TO sms_user;
GRANT ALL PRIVILEGES ON DATABASE tcpaas_voice TO tcpaas;
GRANT ALL PRIVILEGES ON DATABASE number_service TO number_user;

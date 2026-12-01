\getenv runtime_password ECMS_DATABASE_PASSWORD
CREATE ROLE ecms_app LOGIN PASSWORD :'runtime_password';
GRANT CONNECT ON DATABASE ecms TO ecms_app;

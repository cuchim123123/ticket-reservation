CREATE ROLE ecms_app LOGIN PASSWORD 'local-ecms';
GRANT CONNECT ON DATABASE ecms TO ecms_app;

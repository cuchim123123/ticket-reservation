CREATE TABLE roles(code text PRIMARY KEY CHECK(code IN ('ADMIN','ORGANIZER','STAFF','ATTENDEE')));
INSERT INTO roles VALUES ('ADMIN'),('ORGANIZER'),('STAFF'),('ATTENDEE');
CREATE TABLE users(
 id uuid PRIMARY KEY, email text NOT NULL UNIQUE CHECK(email=lower(btrim(email)) AND length(email)>0),
 display_name text NOT NULL CHECK(length(btrim(display_name))>0), password_hash text NOT NULL,
 role_code text NOT NULL REFERENCES roles(code), active boolean NOT NULL DEFAULT true,
 session_version bigint NOT NULL DEFAULT 0 CHECK(session_version>=0));
CREATE INDEX users_role ON users(role_code,active,id);

CREATE TABLE venues(id uuid PRIMARY KEY, name text NOT NULL CHECK(length(btrim(name))>0),
 address text NOT NULL DEFAULT '',active boolean NOT NULL DEFAULT true);
CREATE TABLE rooms(id uuid PRIMARY KEY,venue_id uuid NOT NULL REFERENCES venues(id),name text NOT NULL CHECK(length(btrim(name))>0),
 capacity integer NOT NULL CHECK(capacity>0),active boolean NOT NULL DEFAULT true);
CREATE UNIQUE INDEX room_name ON rooms(venue_id,lower(btrim(name)));
CREATE TABLE speakers(id uuid PRIMARY KEY,name text NOT NULL CHECK(length(btrim(name))>0),bio text NOT NULL DEFAULT '',
 contact_email text,active boolean NOT NULL DEFAULT true);
CREATE TABLE events(
 id uuid PRIMARY KEY,organizer_id uuid NOT NULL REFERENCES users(id),title text NOT NULL CHECK(length(btrim(title))>0),
 description text NOT NULL DEFAULT '',type text NOT NULL CHECK(type IN ('CONFERENCE','SEMINAR','WORKSHOP','SYMPOSIUM','MEETING')),
 timezone text NOT NULL,starts_at timestamptz(3) NOT NULL,ends_at timestamptz(3) NOT NULL,
 capacity integer NOT NULL CHECK(capacity>0),registration_opens_at timestamptz(3) NOT NULL,registration_closes_at timestamptz(3) NOT NULL,
 cancellation_deadline timestamptz(3) NOT NULL,status text NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','PUBLISHED','ONGOING','COMPLETED','CANCELLED')),
 published_at timestamptz(3),
 CHECK(starts_at<ends_at),CHECK(registration_opens_at<registration_closes_at AND registration_closes_at<=starts_at),
 CHECK(registration_opens_at<=cancellation_deadline AND cancellation_deadline<=starts_at),
 CHECK((status='DRAFT' AND published_at IS NULL) OR (status IN ('PUBLISHED','ONGOING','COMPLETED') AND published_at IS NOT NULL) OR status='CANCELLED'),
 CHECK(published_at IS NULL OR published_at<starts_at));
CREATE INDEX events_owner ON events(organizer_id,status,id);
CREATE INDEX events_public ON events(status,starts_at,id);
CREATE TABLE event_staff_assignments(event_id uuid NOT NULL REFERENCES events(id),user_id uuid NOT NULL REFERENCES users(id),
 PRIMARY KEY(event_id,user_id));
CREATE INDEX staff_user ON event_staff_assignments(user_id,event_id);

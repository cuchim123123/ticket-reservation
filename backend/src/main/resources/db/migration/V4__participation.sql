CREATE TABLE event_registrations(
 id uuid PRIMARY KEY,event_id uuid NOT NULL REFERENCES events(id),attendee_id uuid NOT NULL REFERENCES users(id),code text NOT NULL UNIQUE CHECK(length(code)>0),
 status text NOT NULL DEFAULT 'CONFIRMED' CHECK(status IN ('CONFIRMED','CANCELLED')),
 registered_at timestamptz(3) NOT NULL,cancelled_at timestamptz(3),UNIQUE(id,event_id),
 CHECK(status='CONFIRMED' AND cancelled_at IS NULL OR status='CANCELLED' AND cancelled_at IS NOT NULL AND cancelled_at>=registered_at));
CREATE UNIQUE INDEX active_registration ON event_registrations(event_id,attendee_id) WHERE status='CONFIRMED';
CREATE INDEX registration_count ON event_registrations(event_id,status);
CREATE INDEX registration_owner ON event_registrations(attendee_id,registered_at DESC,id);
CREATE TABLE session_reservations(
 id uuid PRIMARY KEY,event_id uuid NOT NULL,registration_id uuid NOT NULL,session_id uuid NOT NULL,
 status text NOT NULL DEFAULT 'CONFIRMED' CHECK(status IN ('CONFIRMED','CANCELLED')),
 reserved_at timestamptz(3) NOT NULL,cancelled_at timestamptz(3),
 FOREIGN KEY(registration_id,event_id) REFERENCES event_registrations(id,event_id),
 FOREIGN KEY(session_id,event_id) REFERENCES sessions(id,event_id),
 CHECK(status='CONFIRMED' AND cancelled_at IS NULL OR status='CANCELLED' AND cancelled_at IS NOT NULL AND cancelled_at>=reserved_at));
CREATE UNIQUE INDEX active_reservation ON session_reservations(registration_id,session_id) WHERE status='CONFIRMED';
CREATE INDEX reservation_count ON session_reservations(session_id,status);
CREATE INDEX reservation_parent ON session_reservations(registration_id,status);

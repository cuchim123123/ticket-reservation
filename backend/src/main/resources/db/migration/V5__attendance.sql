CREATE TABLE event_attendance(registration_id uuid PRIMARY KEY REFERENCES event_registrations(id),
 staff_id uuid NOT NULL REFERENCES users(id),checked_in_at timestamptz(3) NOT NULL);
CREATE TABLE session_attendance(reservation_id uuid PRIMARY KEY REFERENCES session_reservations(id),
 staff_id uuid NOT NULL REFERENCES users(id),checked_in_at timestamptz(3) NOT NULL);

CREATE TABLE event_covers (
  event_id uuid PRIMARY KEY REFERENCES events(id),
  revision uuid NOT NULL,
  media_type text NOT NULL CHECK (media_type IN ('image/jpeg','image/png')),
  image bytea NOT NULL CHECK (octet_length(image) BETWEEN 1 AND 4194304)
);

CREATE TABLE waitlist_entries (
  event_id uuid NOT NULL REFERENCES events(id),
  session_id uuid,
  attendee_id uuid NOT NULL REFERENCES users(id),
  joined_at timestamptz(3) NOT NULL,
  FOREIGN KEY (session_id,event_id) REFERENCES sessions(id,event_id),
  UNIQUE NULLS NOT DISTINCT (event_id,session_id,attendee_id)
);
CREATE INDEX waitlist_attendee ON waitlist_entries(attendee_id,joined_at);
DO $$
BEGIN
  IF EXISTS (SELECT FROM pg_roles WHERE rolname='ecms_app') THEN
    GRANT SELECT,INSERT,UPDATE,DELETE ON event_covers TO ecms_app;
    GRANT SELECT,INSERT,DELETE ON waitlist_entries TO ecms_app;
  END IF;
END $$;

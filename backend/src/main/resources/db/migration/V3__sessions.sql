CREATE TABLE sessions(
 id uuid PRIMARY KEY,event_id uuid NOT NULL REFERENCES events(id),title text NOT NULL CHECK(length(btrim(title))>0),
 description text NOT NULL DEFAULT '',admission_mode text NOT NULL CHECK(admission_mode IN ('OPEN','RESERVATION_REQUIRED')),
 capacity integer NOT NULL CHECK(capacity>0),status text NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','SCHEDULED','CANCELLED')),
 public_at timestamptz(3),room_id uuid REFERENCES rooms(id),starts_at timestamptz(3),ends_at timestamptz(3),
 reservation_opens_at timestamptz(3),reservation_closes_at timestamptz(3),UNIQUE(id,event_id),
 CHECK((room_id IS NULL AND starts_at IS NULL AND ends_at IS NULL) OR
       (room_id IS NOT NULL AND starts_at IS NOT NULL AND ends_at IS NOT NULL AND starts_at<ends_at)),
 CHECK(status<>'DRAFT' OR (room_id IS NULL AND public_at IS NULL)),
 CHECK(status<>'SCHEDULED' OR room_id IS NOT NULL),
 CHECK(public_at IS NULL OR room_id IS NOT NULL),
 CHECK((admission_mode='OPEN' OR room_id IS NULL) AND reservation_opens_at IS NULL AND reservation_closes_at IS NULL
       OR admission_mode='RESERVATION_REQUIRED' AND room_id IS NOT NULL AND reservation_opens_at IS NOT NULL
       AND reservation_closes_at IS NOT NULL AND reservation_opens_at<reservation_closes_at AND reservation_closes_at<=starts_at));
CREATE INDEX session_agenda ON sessions(event_id,status,starts_at,id);
CREATE INDEX session_room ON sessions(room_id,starts_at,ends_at) WHERE status='SCHEDULED';
CREATE TABLE session_speakers(session_id uuid NOT NULL REFERENCES sessions(id),speaker_id uuid NOT NULL REFERENCES speakers(id),
 PRIMARY KEY(session_id,speaker_id));
CREATE INDEX speaker_allocations ON session_speakers(speaker_id,session_id);

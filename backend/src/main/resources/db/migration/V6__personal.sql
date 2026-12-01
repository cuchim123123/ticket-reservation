CREATE TABLE agenda_items(registration_id uuid NOT NULL,session_id uuid NOT NULL,event_id uuid NOT NULL,created_at timestamptz(3) NOT NULL,
 PRIMARY KEY(registration_id,session_id),FOREIGN KEY(registration_id,event_id) REFERENCES event_registrations(id,event_id),
 FOREIGN KEY(session_id,event_id) REFERENCES sessions(id,event_id));
CREATE TABLE notifications(id uuid PRIMARY KEY,user_id uuid NOT NULL REFERENCES users(id),event_id uuid NOT NULL REFERENCES events(id),
 session_id uuid,type text NOT NULL CHECK(type IN ('REGISTRATION_CONFIRMED','RESERVATION_CONFIRMED','REGISTRATION_CANCELLED','RESERVATION_CANCELLED','EVENT_CANCELLED','SESSION_CANCELLED','SCHEDULE_CHANGED')),
 title text NOT NULL CHECK(length(title)>0),message text NOT NULL CHECK(length(message)>0),
 created_at timestamptz(3) NOT NULL,read_at timestamptz(3),
 FOREIGN KEY(session_id,event_id) REFERENCES sessions(id,event_id),CHECK(read_at IS NULL OR read_at>=created_at));
CREATE INDEX notification_inbox ON notifications(user_id,created_at DESC,id);

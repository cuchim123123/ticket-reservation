CREATE TABLE archived_action_notifications AS SELECT * FROM notifications WHERE type <> 'EVENT_CANCELLED';
DELETE FROM notifications WHERE type <> 'EVENT_CANCELLED';
ALTER TABLE notifications DROP CONSTRAINT notifications_type_check;
ALTER TABLE notifications ADD CONSTRAINT notifications_type_check CHECK (type IN ('EVENT_REMINDER_3D','EVENT_REMINDER_1D','EVENT_STARTED','EVENT_CANCELLED'));
ALTER TABLE notifications ADD COLUMN dedupe_key text;
UPDATE notifications SET dedupe_key = 'legacy:' || id;
ALTER TABLE notifications ALTER COLUMN dedupe_key SET NOT NULL;
ALTER TABLE notifications ADD CONSTRAINT notification_occurrence UNIQUE(user_id,dedupe_key);
CREATE INDEX notification_cursor ON notifications(user_id,created_at DESC,id DESC);
CREATE INDEX notification_unread ON notifications(user_id,created_at DESC,id DESC) WHERE read_at IS NULL;
CREATE INDEX notification_event_access ON notifications(user_id,event_id) WHERE type='EVENT_CANCELLED';

CREATE TABLE event_reminder_jobs (
  event_id uuid NOT NULL REFERENCES events(id),
  scheduled_start timestamptz(3) NOT NULL,
  type text NOT NULL CHECK (type IN ('EVENT_REMINDER_3D','EVENT_REMINDER_1D')),
  due_at timestamptz(3) NOT NULL,
  useful_until timestamptz(3) NOT NULL CHECK (useful_until > due_at),
  completed_at timestamptz(3),
  PRIMARY KEY (event_id, scheduled_start, type)
);
CREATE INDEX event_reminders_due ON event_reminder_jobs(due_at,event_id) WHERE completed_at IS NULL;
GRANT SELECT, INSERT, UPDATE, DELETE ON event_reminder_jobs TO ecms_app;

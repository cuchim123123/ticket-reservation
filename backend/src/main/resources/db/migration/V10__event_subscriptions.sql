CREATE TABLE event_subscriptions (
  user_id uuid NOT NULL REFERENCES users(id),
  event_id uuid NOT NULL REFERENCES events(id),
  subscribed_at timestamptz(3) NOT NULL,
  PRIMARY KEY (user_id, event_id)
);
CREATE INDEX event_subscriptions_recipients ON event_subscriptions(event_id, subscribed_at, user_id);
GRANT SELECT, INSERT, DELETE ON event_subscriptions TO ecms_app;

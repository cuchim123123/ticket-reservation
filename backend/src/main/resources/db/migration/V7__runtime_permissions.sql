-- Runtime identity is provisioned by local/production database setup before application startup.
-- Existing deployments using an operator-selected runtime name can apply equivalent grants separately.
DO $$
BEGIN
 IF EXISTS (SELECT FROM pg_roles WHERE rolname='ecms_app') THEN
  GRANT USAGE ON SCHEMA public TO ecms_app;
  GRANT SELECT,INSERT,UPDATE ON roles,users,venues,rooms,speakers,events,event_staff_assignments,sessions,session_speakers,event_registrations,session_reservations,event_attendance,session_attendance,agenda_items,notifications TO ecms_app;
  GRANT DELETE ON event_staff_assignments,session_speakers,agenda_items TO ecms_app;
  REVOKE INSERT,UPDATE ON roles FROM ecms_app;
  GRANT UPDATE(code) ON roles TO ecms_app;
  REVOKE UPDATE,DELETE,TRUNCATE ON event_attendance,session_attendance FROM ecms_app;
 END IF;
END $$;

INSERT INTO users(id,email,display_name,password_hash,role_code,active)
SELECT ('10000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,'perf'||i||'@example.test','Performance '||i,
(select password_hash from users where email='mai@example.test'),'ATTENDEE',true FROM generate_series(1,120)i;
INSERT INTO rooms(id,venue_id,name,capacity,active)
SELECT ('20000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,'00000000-0000-4000-8000-000000000011','Performance room '||i,200,true FROM generate_series(1,20)i;
INSERT INTO events(id,organizer_id,title,description,type,timezone,starts_at,ends_at,capacity,registration_opens_at,registration_closes_at,cancellation_deadline,status,published_at)
SELECT ('30000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,'00000000-0000-4000-8000-000000000002','Performance event '||i,'Performance fixture','CONFERENCE','UTC',
'2026-12-06T02:00Z','2026-12-06T10:00Z',200,'2026-11-20T02:00Z','2026-12-06T01:00Z','2026-12-06T01:30Z','PUBLISHED','2026-11-25T02:00Z' FROM generate_series(1,20)i;
INSERT INTO sessions(id,event_id,title,description,admission_mode,capacity,status,public_at,room_id,starts_at,ends_at,reservation_opens_at,reservation_closes_at)
SELECT ('40000000-0000-4000-8000-'||lpad((i*10+j)::text,12,'0'))::uuid,('30000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,
'Performance session '||j,'Fixture','RESERVATION_REQUIRED',120,'SCHEDULED','2026-11-25T02:00Z',('20000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,
'2026-12-06T02:00Z'::timestamptz+j*interval '30 minutes','2026-12-06T02:30Z'::timestamptz+j*interval '30 minutes',
'2026-11-20T02:00Z','2026-12-06T02:00Z'::timestamptz+j*interval '30 minutes' FROM generate_series(1,20)i CROSS JOIN generate_series(0,9)j;
INSERT INTO event_registrations(id,event_id,attendee_id,code,status,registered_at,cancelled_at)
SELECT ('50000000-0000-4000-8000-'||lpad((i*100+j)::text,12,'0'))::uuid,('30000000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,
('10000000-0000-4000-8000-'||lpad(j::text,12,'0'))::uuid,'PERF-'||i||'-'||j,'CONFIRMED','2026-11-28T02:00Z',NULL FROM generate_series(1,20)i CROSS JOIN generate_series(1,100)j;
INSERT INTO event_staff_assignments SELECT id,'00000000-0000-4000-8000-000000000004' FROM events WHERE id::text LIKE '30000000%';


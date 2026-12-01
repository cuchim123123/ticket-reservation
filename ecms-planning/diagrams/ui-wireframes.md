# UI wireframes (low-fidelity text source)
Shared shell: logo | role navigation | account/logout. Consistent status pills, field errors, confirm dialogs. No mock payment flow. Public browse/detail, role-specific actions after login.

## Organizer / Event workspace
```
[Events] [Venues & Rooms] [Speakers]                        [Account]
Events                                     [+ Create Event]
[Search] [Status filter]  Title | Date | Status | Registrations | Open
---------------------------------------------------------------
Event title [DRAFT]                             [Publish] [Cancel]
[Overview] [Sessions & Schedule] [Staff] [Attendees] [Reports]
Date/time | capacity | registration window | [Edit]
Schedule: Time | Session | Room | Speakers | Admission | Capacity | Edit
[+ Add Session] [Schedule] [Assign Speakers]  [Conflict error panel]
```
## Attendee / Event detail
```
[Browse] [My Registrations] [My Agenda] [Notifications*]
Event title | date | venue | registration status
[Register] or [View code] [Cancel registration]
Agenda: [Day] [Time] [Room] [Session type]
09:00 Keynote | Room A | OPEN          [Bookmark*]
10:00 Workshop | Room B | RESERVED      [Reserve / Cancel]
        Available seats (informational) | reservation status
```
## Event Staff
```
[Assigned Events] > Event title
[Event Check-in] [Reserved Session Check-in] [Attendance list]
[Select session if applicable] [Enter registration code] [Check in]
Result: confirmed | duplicate | denied reason
Attendee list | registration status | attendance time | search/filter
```
## Administrator
```
[Users]                                     [+ Create account]
[Search] [Role] [Active]
Name | Email | Role | Active | [Edit] [Deactivate]
```
## Reporting
```
Event title | Event status
Confirmed registrations | Cancellations | Checked-in attendees | Rate
Session table: type | capacity | confirmed reservations | checked in
Open sessions: attendance not tracked, display N/A instead of zero.
```
*Should-have; omit if not implemented. Navigation follows use cases; future graphical UI must match these screen contracts and real backend behavior.

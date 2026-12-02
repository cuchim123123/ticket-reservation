import { useState } from "react";
import { X } from "lucide-react";
import type {
  Workspace,
  Session,
  SessionInput,
} from "../../api/contracts/types";
import { useAction, useRead } from "../../app/state";
import { Confirm, ErrorMessage, Field, Save, Status } from "../../shared/ui";
import { localInput, toInstant } from "../../shared/time";
export function SessionEditor({
  data,
  session,
  close,
  saved,
}: {
  data: Workspace;
  session?: Session;
  close: () => void;
  saved: (id: string) => void;
}) {
  const [details, setDetails] = useState<SessionInput>(
    session ?? { title: "", description: "", mode: "OPEN", capacity: 20 },
  );
  const [roomId, setRoom] = useState(
    session?.roomId ?? data.rooms.find((r) => r.active)?.id ?? "",
  );
  const zone = data.event.timezone,
    meta = useRead("meta");
  const [startsAt, setStart] = useState(
      localInput(session?.startsAt ?? data.event.startsAt, zone),
    ),
    [endsAt, setEnd] = useState(
      localInput(session?.endsAt ?? data.event.endsAt, zone),
    );
  const [open, setOpen] = useState(
      localInput(
        session?.reservationOpensAt ?? data.event.registrationOpensAt,
        zone,
      ),
    ),
    [closed, setClosed] = useState(
      localInput(
        session?.reservationClosesAt ??
          session?.startsAt ??
          data.event.startsAt,
        zone,
      ),
    );
  const [speakerIds, setSpeakers] = useState(session?.speakerIds ?? []),
    [localError, setLocalError] = useState<unknown>(null);
  const save = useAction("saveSession", "Session details saved"),
    schedule = useAction("schedule", "Schedule saved"),
    speakers = useAction("speakers", "Speaker assignments saved"),
    cancel = useAction("cancelSession", "Session cancelled");
  const editable =
    !["CANCELLED", "COMPLETED"].includes(data.event.status) &&
    (meta.data?.now ?? "") < data.event.endsAt &&
    session?.status !== "CANCELLED" &&
    (!session?.startsAt || (meta.data?.now ?? "") < session.startsAt);
  return (
    <aside className="session-editor surface">
      <div className="section-heading">
        <h2>{session ? "Session editor" : "New session"}</h2>
        <button
          className="button secondary"
          aria-label="Close session editor"
          onClick={close}
        >
          <X size={19} /> Back to schedule
        </button>
      </div>
      {session && <Status value={session.status} />}
      <ErrorMessage
        error={
          localError ??
          save.error ??
          schedule.error ??
          speakers.error ??
          cancel.error
        }
      />
      {!editable && (
        <p className="warning">
          This session is read-only because its lifecycle or time window has
          closed.
        </p>
      )}
      <form
        onSubmit={async (e) => {
          e.preventDefault();
          const result = await save.run({
            eventId: data.event.id,
            id: session?.id,
            data: details,
          });
          if (result) saved(result.id);
        }}
      >
        <fieldset disabled={!editable || save.isPending}>
          <Field label="Session title">
            <input
              required
              value={details.title}
              onChange={(e) =>
                setDetails({ ...details, title: e.target.value })
              }
            />
          </Field>
          <Field label="Description">
            <textarea
              rows={2}
              value={details.description}
              onChange={(e) =>
                setDetails({ ...details, description: e.target.value })
              }
            />
          </Field>
          <div className="form-grid">
            <Field label="Admission">
              <select
                disabled={!!session?.publicAt}
                value={details.mode}
                onChange={(e) =>
                  setDetails({
                    ...details,
                    mode: e.target.value as SessionInput["mode"],
                  })
                }
              >
                <option value="OPEN">Open access</option>
                <option value="RESERVATION_REQUIRED">Reserved</option>
              </select>
            </Field>
            <Field label="Session capacity">
              <input
                type="number"
                required
                min={1}
                step={1}
                value={details.capacity}
                onChange={(e) =>
                  setDetails({ ...details, capacity: e.target.valueAsNumber })
                }
              />
            </Field>
          </div>
          <Save
            pending={save.isPending}
            label={session ? "Save details" : "Create session"}
          />
        </fieldset>
      </form>
      {session && (
        <>
          <form
            className="editor-section"
            onSubmit={async (e) => {
              e.preventDefault();
              setLocalError(null);
              try {
                await schedule.run({
                  eventId: data.event.id,
                  id: session.id,
                  data: {
                    roomId,
                    startsAt: toInstant(startsAt, zone),
                    endsAt: toInstant(endsAt, zone),
                    reservationOpensAt:
                      session.mode === "OPEN" ? null : toInstant(open, zone),
                    reservationClosesAt:
                      session.mode === "OPEN" ? null : toInstant(closed, zone),
                  },
                });
              } catch (error) {
                setLocalError(error);
              }
            }}
          >
            <h3>Room & time</h3>
            <p className="small muted">{zone}</p>
            <fieldset disabled={!editable || schedule.isPending}>
              <Field label="Room">
                <select
                  required
                  value={roomId}
                  onChange={(e) => setRoom(e.target.value)}
                >
                  {data.rooms
                    .filter((r) => r.active || r.id === roomId)
                    .map((r) => (
                      <option key={r.id} value={r.id}>
                        {r.name} · {r.capacity} places
                      </option>
                    ))}
                </select>
              </Field>
              <Field label="Session start">
                <input
                  type="datetime-local"
                  required
                  value={startsAt}
                  onChange={(e) => setStart(e.target.value)}
                />
              </Field>
              <Field label="Session end">
                <input
                  type="datetime-local"
                  required
                  value={endsAt}
                  onChange={(e) => setEnd(e.target.value)}
                />
              </Field>
              {session.mode === "RESERVATION_REQUIRED" && (
                <>
                  <Field label="Reservations open">
                    <input
                      type="datetime-local"
                      required
                      value={open}
                      onChange={(e) => setOpen(e.target.value)}
                    />
                  </Field>
                  <Field label="Reservations close">
                    <input
                      type="datetime-local"
                      required
                      value={closed}
                      onChange={(e) => setClosed(e.target.value)}
                    />
                  </Field>
                </>
              )}
              <Save pending={schedule.isPending} label="Save schedule" />
            </fieldset>
          </form>
          <form
            className="editor-section"
            onSubmit={(e) => {
              e.preventDefault();
              void speakers.run({
                eventId: data.event.id,
                id: session.id,
                speakerIds,
              });
            }}
          >
            <h3>Speakers</h3>
            <fieldset disabled={!editable || speakers.isPending}>
              {data.speakers
                .filter((p) => p.active || speakerIds.includes(p.id))
                .map((p) => (
                  <label className="check" key={p.id}>
                    <input
                      type="checkbox"
                      checked={speakerIds.includes(p.id)}
                      onChange={(e) =>
                        setSpeakers(
                          e.target.checked
                            ? [...speakerIds, p.id]
                            : speakerIds.filter((id) => id !== p.id),
                        )
                      }
                    />
                    {p.name}
                  </label>
                ))}
              {!data.speakers.length && (
                <p className="muted">
                  Add speaker profiles from the resource library.
                </p>
              )}
              <Save pending={speakers.isPending} label="Save speakers" />
            </fieldset>
          </form>
          {editable && (
            <div className="editor-section">
              <Confirm
                danger
                label="Cancel session"
                title="Cancel this session?"
                pending={cancel.isPending}
                onConfirm={async () => {
                  const r = await cancel.run({
                    eventId: data.event.id,
                    id: session.id,
                  });
                  if (r) close();
                }}
              >
                Active reservations will be cancelled and capacity released.
                History and attendance are retained. A replacement starts with
                fresh bookings.
              </Confirm>
            </div>
          )}
        </>
      )}
    </aside>
  );
}

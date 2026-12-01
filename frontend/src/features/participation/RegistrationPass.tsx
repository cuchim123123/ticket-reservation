import { useState } from "react";
import { QRCodeSVG } from "qrcode.react";
import { CalendarDays, Check, Copy, MapPin, Ticket } from "lucide-react";
import type { Event, Venue } from "../../api/contracts/types";
import { EventCover } from "../events/EventCover";
import { date, time } from "../../shared/time";
import { Status } from "../../shared/ui";

export function RegistrationPass({
  event,
  venues,
  code,
  cancelled = false,
  checkedInAt,
}: {
  event: Event;
  venues: Venue[];
  code?: string;
  cancelled?: boolean;
  checkedInAt?: string;
}) {
  const [copied, setCopied] = useState(false);
  const [copyFailed, setCopyFailed] = useState(false);
  const active = !!code && !cancelled;
  return (
    <section
      className={
        "registration-pass code-panel" + (cancelled ? " invalid-code" : "")
      }
      aria-label="Registration pass"
    >
      <EventCover event={event} className="pass-cover" />
      <div className="pass-content">
        <div className="pass-heading">
          <Ticket size={20} />
          <span>Event pass</span>
          <Status
            value={
              cancelled ? "CANCELLED" : checkedInAt ? "CHECKED_IN" : "CONFIRMED"
            }
          />
        </div>
        <h3>{event.title}</h3>
        <div className="pass-facts">
          <span>
            <CalendarDays size={17} />
            <span>
              {date(event.startsAt, event.timezone)} ·{" "}
              {time(event.startsAt, event.timezone)}–
              {time(event.endsAt, event.timezone)}
              <small>{event.timezone}</small>
            </span>
          </span>
          <span>
            <MapPin size={17} />
            <span>
              {venues.length
                ? venues.map((v) => v.name).join(" · ")
                : "Venue to be announced"}
              {venues.length === 1 && venues[0]?.address && (
                <small>{venues[0].address}</small>
              )}
            </span>
          </span>
        </div>
        {checkedInAt && (
          <p className="pass-attendance">
            <Check size={16} /> Checked in at{" "}
            {time(checkedInAt, event.timezone)}
          </p>
        )}
      </div>
      {active ? (
        <div className="pass-scan">
          <QRCodeSVG
            value={code}
            size={156}
            marginSize={4}
            level="M"
            title="Registration code QR"
            data-testid="registration-qr"
          />
          <div>
            <span className="pass-code-label">Registration code</span>
            <code>{code}</code>
            {navigator.clipboard && (
              <button
                type="button"
                className="button secondary small-button"
                onClick={async () => {
                  try {
                    await navigator.clipboard.writeText(code);
                    setCopied(true);
                    setCopyFailed(false);
                  } catch {
                    setCopyFailed(true);
                  }
                }}
              >
                <Copy size={14} />
                {copied ? "Copied" : "Copy code"}
              </button>
            )}
            <span className="small" role="status">
              {copyFailed ? "Select the code to copy it." : ""}
            </span>
          </div>
        </div>
      ) : (
        <p className="pass-inactive">Cancelled registration</p>
      )}
    </section>
  );
}

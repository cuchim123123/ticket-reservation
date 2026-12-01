import { useEffect, useState } from "react";
import { CalendarDays, ImagePlus } from "lucide-react";
import type { Event } from "../../api/contracts/types";
import { useAction } from "../../app/state";
import { ErrorMessage, Confirm } from "../../shared/ui";

type CoverEvent = Pick<Event, "id" | "type" | "coverKey" | "demoCover">;
function coverSource(event: CoverEvent) {
  return (
    event.demoCover ||
    (event.coverKey
      ? "/api/v1/events/" + event.id + "/cover?v=" + event.coverKey
      : undefined)
  );
}
export function EventCover({
  event,
  className = "",
  preview,
}: {
  event: CoverEvent;
  className?: string;
  preview?: string;
}) {
  const source = preview ?? coverSource(event);
  const [broken, setBroken] = useState<string>();
  return (
    <div
      className={
        "event-cover theme-" + event.type.toLowerCase() + " " + className
      }
      aria-hidden="true"
    >
      {source && broken !== source ? (
        <img src={source} alt="" onError={() => setBroken(source)} />
      ) : (
        <div className="cover-fallback">
          <CalendarDays size={44} strokeWidth={1.15} />
        </div>
      )}
    </div>
  );
}

const types = ["image/jpeg", "image/png"];
export function CoverPicker({
  event,
  file,
  onSelect,
  busy = false,
}: {
  event: CoverEvent;
  file?: File;
  onSelect: (file: File | undefined) => void;
  busy?: boolean;
}) {
  const [preview, setPreview] = useState<string>();
  const [validation, setValidation] = useState("");
  const hasCover = !!coverSource(event);
  useEffect(() => {
    if (!file) {
      setPreview(undefined);
      return;
    }
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);
  return (
    <>
      {" "}
      <EventCover event={event} preview={preview} />
      <label className="cover-picker">
        <ImagePlus size={18} />
        <span>
          {hasCover ? "Choose a replacement" : "Choose a cover image"}
          <small>JPEG or PNG · 4 MiB maximum</small>
        </span>
        <input
          type="file"
          accept={types.join(",")}
          aria-label="Choose cover image"
          disabled={busy}
          onChange={(e) => {
            const selected = e.target.files?.[0];
            e.target.value = "";
            setValidation("");
            if (!selected) return;
            if (
              !types.includes(selected.type) ||
              selected.size > 4 * 1024 * 1024 ||
              !selected.size
            ) {
              onSelect(undefined);
              setValidation("Choose a JPEG or PNG image up to 4 MiB.");
              return;
            }
            onSelect(selected);
          }}
        />
      </label>
      {validation && (
        <p role="alert" className="small">
          {validation}
        </p>
      )}
    </>
  );
}

export function CoverEditor({ event }: { event: Event }) {
  const [file, setFile] = useState<File>();
  const upload = useAction("replaceCover", "Cover image saved");
  const remove = useAction("removeCover", "Cover image removed");
  const hasCover = !!coverSource(event);
  const busy = upload.isPending || remove.isPending;
  return (
    <section className="surface cover-editor">
      <div className="section-heading">
        <h2>Cover image</h2>
      </div>
      <CoverPicker event={event} file={file} onSelect={setFile} busy={busy} />
      <ErrorMessage error={upload.error ?? remove.error} />
      <div className="form-actions">
        {file && (
          <>
            <button
              type="button"
              className="button secondary"
              disabled={busy}
              onClick={() => setFile(undefined)}
            >
              Discard preview
            </button>
            <button
              type="button"
              className="button primary"
              disabled={busy}
              onClick={async () => {
                if (
                  (await upload.run({ eventId: event.id, image: file })) ===
                  null
                )
                  setFile(undefined);
              }}
            >
              {upload.isPending ? "Uploading…" : "Save cover"}
            </button>
          </>
        )}
        {!file && hasCover && (
          <Confirm
            danger
            label="Remove cover"
            title="Remove this cover image?"
            pending={busy}
            onConfirm={() => remove.run({ eventId: event.id })}
          >
            The event will use its default cover.
          </Confirm>
        )}
      </div>
    </section>
  );
}

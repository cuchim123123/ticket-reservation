import { Link, useLocation } from "react-router-dom";
import {
  Children,
  cloneElement,
  isValidElement,
  useEffect,
  useId,
  useRef,
  useState,
  type ReactNode,
} from "react";
import {
  AlertCircle,
  Check,
  ChevronLeft,
  ChevronRight,
  Search,
  X,
} from "lucide-react";
import { ApiError } from "../api/contracts/types";
import { pretty } from "./time";
export function PageTitle({
  eyebrow,
  title,
  description,
  children,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  children?: ReactNode;
}) {
  return (
    <header className="page-title">
      <div>
        {eyebrow && <p className="eyebrow">{eyebrow}</p>}
        <h1>{title}</h1>
        {description && <p className="muted">{description}</p>}
      </div>
      <div className="title-actions">{children}</div>
    </header>
  );
}
export function Status({ value }: { value: string }) {
  return (
    <span className={"status " + value.toLowerCase()}>
      {pretty(value === "RESERVATION_REQUIRED" ? "reserved" : value)}
    </span>
  );
}
export function ErrorMessage({ error }: { error: unknown }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (error) ref.current?.focus();
  }, [error]);
  if (!error) return null;
  const e =
    error instanceof Error
      ? error
      : new Error("The operation could not be completed.");
  return (
    <div ref={ref} tabIndex={-1} className="error" role="alert">
      <AlertCircle size={18} />
      <div>
        <strong>
          {error instanceof ApiError
            ? pretty(error.code)
            : "Please check your input"}
        </strong>
        <p>{e.message}</p>
        {error instanceof ApiError && error.fieldErrors && (
          <ul>
            {Object.entries(error.fieldErrors).map(([field, messages]) => (
              <li key={field}>
                {pretty(field)} — {messages.join(" ")}
              </li>
            ))}
          </ul>
        )}
        {error instanceof ApiError && error.status === 401 && (
          <Link to="/login">Sign in</Link>
        )}
      </div>
    </div>
  );
}
export function QueryState({
  pending,
  error,
  retry,
  children,
}: {
  pending: boolean;
  error: unknown;
  retry: () => unknown;
  children: ReactNode;
}) {
  if (pending)
    return (
      <div className="loading" role="status">
        <span className="spinner" />
        Loading…
      </div>
    );
  if (error)
    return (
      <div className="surface">
        <ErrorMessage error={error} />
        <button className="button secondary" onClick={() => retry()}>
          Retry
        </button>
      </div>
    );
  return children;
}
export function Empty({
  title,
  children,
}: {
  title: string;
  children?: ReactNode;
}) {
  return (
    <div className="empty">
      <h3>{title}</h3>
      {children}
    </div>
  );
}
export function Field({
  label,
  children,
  hint,
}: {
  label: string;
  children: ReactNode;
  hint?: string;
}) {
  const id = useId();
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {Children.map(children, (child) =>
        isValidElement<{ id?: string; "aria-describedby"?: string }>(child) &&
        ["input", "select", "textarea"].includes(String(child.type))
          ? cloneElement(child, {
              id,
              "aria-describedby": hint ? id + "-hint" : undefined,
            })
          : child,
      )}
      {hint && <small id={id + "-hint"}>{hint}</small>}
    </div>
  );
}
export function Modal({
  title,
  children,
  close,
}: {
  title: string;
  children: ReactNode;
  close: () => void;
}) {
  const ref = useRef<HTMLDialogElement>(null),
    id = useId();
  useEffect(() => {
    const d = ref.current;
    const active = document.activeElement as HTMLElement | null;
    d?.showModal();
    return () => {
      d?.close();
      active?.focus();
    };
  }, []);
  return (
    <dialog ref={ref} aria-labelledby={id} onCancel={close}>
      <div className="modal-heading">
        <h2 id={id}>{title}</h2>
        <button
          type="button"
          className="icon-button"
          onClick={close}
          aria-label="Close dialog"
        >
          <X size={20} />
        </button>
      </div>
      {children}
    </dialog>
  );
}
export function Confirm({
  label,
  title,
  children,
  onConfirm,
  pending,
  danger = false,
}: {
  label: string;
  title: string;
  children: ReactNode;
  onConfirm: () => Promise<unknown>;
  pending?: boolean;
  danger?: boolean;
}) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button
        type="button"
        className={"button " + (danger ? "danger-quiet" : "secondary")}
        onClick={() => setOpen(true)}
        disabled={pending}
      >
        {label}
      </button>
      {open && (
        <Modal
          title={title}
          close={() => {
            if (!pending) setOpen(false);
          }}
        >
          <p>{children}</p>
          <div className="form-actions">
            <button
              className="button secondary"
              disabled={pending}
              onClick={() => setOpen(false)}
            >
              Keep unchanged
            </button>
            <button
              className={"button " + (danger ? "danger" : "primary")}
              disabled={pending}
              onClick={async () => {
                await onConfirm();
                setOpen(false);
              }}
            >
              {pending ? "Working…" : label}
            </button>
          </div>
        </Modal>
      )}
    </>
  );
}
export function Save({
  pending,
  label = "Save changes",
}: {
  pending: boolean;
  label?: string;
}) {
  return (
    <button className="button primary" type="submit" disabled={pending}>
      {pending ? (
        "Saving…"
      ) : (
        <>
          <Check size={16} />
          {label}
        </>
      )}
    </button>
  );
}
export function SearchField({
  value,
  onChange,
  placeholder = "Search",
}: {
  value: string;
  onChange: (s: string) => void;
  placeholder?: string;
}) {
  return (
    <div className="search">
      <Search size={18} />
      <input
        aria-label={placeholder}
        placeholder={placeholder}
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
    </div>
  );
}
export function Pagination({
  page,
  total,
  onPage,
  size = 10,
}: {
  page: number;
  total: number;
  onPage: (n: number) => void;
  size?: number;
}) {
  if (total <= size) return null;
  return (
    <div className="pagination">
      <span>
        {page * size + 1}–{Math.min((page + 1) * size, total)} of {total}
      </span>
      <button
        className="icon-button"
        aria-label="Previous page"
        disabled={!page}
        onClick={() => onPage(page - 1)}
      >
        <ChevronLeft size={18} />
      </button>
      <button
        className="icon-button"
        aria-label="Next page"
        disabled={(page + 1) * size >= total}
        onClick={() => onPage(page + 1)}
      >
        <ChevronRight size={18} />
      </button>
    </div>
  );
}

export function BackLink({
  fallback,
  label = "Back",
  from = [],
}: {
  fallback: string;
  label?: string;
  from?: string[];
}) {
  const location = useLocation();
  const candidate: unknown = location.state?.back;
  const target =
    typeof candidate === "string" &&
    from.includes(candidate.split("?")[0] ?? "")
      ? candidate
      : fallback;
  return (
    <Link className="button secondary back-link" to={target}>
      ← {label}
    </Link>
  );
}

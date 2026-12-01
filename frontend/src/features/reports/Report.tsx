import { useRead } from "../../app/state";
import { Empty, QueryState, Status } from "../../shared/ui";
export const rate = (n: number | null) =>
  n === null
    ? "N/A"
    : new Intl.NumberFormat("en", {
        style: "percent",
        maximumFractionDigits: 1,
      }).format(n);
export function ReportPage({ eventId }: { eventId: string }) {
  const q = useRead("report", { id: eventId });
  return (
    <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
      {q.data && (
        <>
          <div className="section-heading">
            <h2>Attendance report</h2>
            <button
              className="button secondary"
              disabled={q.isFetching}
              onClick={() => void q.refetch()}
            >
              Refresh report
            </button>
          </div>
          <div className="report-metrics">
            {[
              ["Confirmed", q.data.confirmed],
              ["Cancelled records", q.data.cancelled],
              ["Checked in", q.data.checkedIn],
              ["Attendance rate", rate(q.data.rate)],
            ].map(([label, value]) => (
              <div key={label}>
                <span>{label}</span>
                <strong>{value}</strong>
              </div>
            ))}
          </div>
          <section className="surface">
            <h2>Session breakdown</h2>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Session</th>
                    <th>Admission</th>
                    <th>Capacity</th>
                    <th>Confirmed</th>
                    <th>Cancelled</th>
                    <th>Checked in</th>
                    <th>Rate</th>
                  </tr>
                </thead>
                <tbody>
                  {q.data.sessions.map((r) => (
                    <tr key={r.session.id}>
                      <td>
                        <strong>{r.session.title}</strong>
                        {r.session.status === "CANCELLED" && (
                          <Status value="CANCELLED" />
                        )}
                      </td>
                      <td>
                        <Status value={r.mode} />
                      </td>
                      <td>{r.capacity}</td>
                      <td>{r.counts?.confirmed ?? "N/A"}</td>
                      <td>{r.counts?.cancelled ?? "N/A"}</td>
                      <td>{r.counts?.checkedIn ?? "N/A"}</td>
                      <td>{rate(r.counts?.rate ?? null)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {!q.data.sessions.length && <Empty title="No scheduled sessions" />}
          </section>
          <p className="report-note">
            Confirmed includes checked-in attendees. Cancellations count
            historical records. Open-session admission and attendance are
            managed on site.
          </p>
        </>
      )}
    </QueryState>
  );
}

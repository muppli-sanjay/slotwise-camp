import { useEffect, useState } from 'react';
import { api } from '../api';

const pad = (n) => String(n).padStart(2, '0');

export default function ReportsPage() {
  const [from, setFrom] = useState('2026-12-01');
  const [to, setTo] = useState('2026-12-07');
  const [reports, setReports] = useState(null);
  const [message, setMessage] = useState(null);

  async function load() {
    setMessage(null);
    if (!from || !to) return;
    const query = `?from=${from}&to=${to}`;
    try {
      const [utilization, peakHours, topUsers, cancellations] = await Promise.all([
        api(`/api/reports/utilization${query}`),
        api(`/api/reports/peak-hours${query}`),
        api(`/api/reports/top-users${query}`),
        api(`/api/reports/cancellation-rates${query}`),
      ]);
      setReports({ utilization, peakHours, topUsers, cancellations });
    } catch (e) {
      setReports(null);
      setMessage({ type: 'error', text: e.message });
    }
  }

  useEffect(() => {
    load();
  }, []);

  return (
    <div>
      <h2>Reports</h2>

      <div className="row">
        <label>From <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></label>
        <label>To <input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></label>
        <button onClick={load}>Show reports</button>
      </div>

      {message && <p className={message.type}>{message.text}</p>}

      {reports && (
        <>
          <h3>Utilization (08:00-20:00 counted as open)</h3>
          <table>
            <thead>
              <tr><th>Rank</th><th>Resource</th><th>Booked / open hours</th><th>Utilization</th></tr>
            </thead>
            <tbody>
              {reports.utilization.map((r) => (
                <tr key={r.resourceId}>
                  <td>#{r.rank}</td>
                  <td>{r.resourceName}</td>
                  <td>{r.bookedHours} of {r.openHours}</td>
                  <td>
                    <div className="bar">
                      <span style={{ width: `${Math.min(r.utilizationPct, 100)}%` }} />
                    </div>
                    {r.utilizationPct}%
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          <h3>Peak hours (top 5)</h3>
          {reports.peakHours.length === 0 && <p className="muted">No bookings in this range.</p>}
          {reports.peakHours.length > 0 && (
            <table>
              <thead>
                <tr><th>Rank</th><th>Hour</th><th>Bookings</th></tr>
              </thead>
              <tbody>
                {reports.peakHours.map((p) => (
                  <tr key={p.hourOfDay}>
                    <td>#{p.rank}</td>
                    <td>{pad(p.hourOfDay)}:00 - {pad(p.hourOfDay + 1)}:00</td>
                    <td>{p.bookings}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}

          <h3>Top users (top 5)</h3>
          {reports.topUsers.length === 0 && <p className="muted">No bookings in this range.</p>}
          {reports.topUsers.length > 0 && (
            <table>
              <thead>
                <tr><th>Rank</th><th>User</th><th>Bookings</th><th>Hours</th><th>Share of all bookings</th></tr>
              </thead>
              <tbody>
                {reports.topUsers.map((u) => (
                  <tr key={u.userId}>
                    <td>#{u.rank}</td>
                    <td>{u.name}</td>
                    <td>{u.bookings}</td>
                    <td>{u.hours}</td>
                    <td>{u.sharePct}%</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}

          <h3>Cancellation rate</h3>
          {reports.cancellations.length === 0 && <p className="muted">No bookings in this range.</p>}
          {reports.cancellations.length > 0 && (
            <>
              <table>
                <thead>
                  <tr><th>Resource</th><th>Cancelled</th><th>Total</th><th>Rate</th></tr>
                </thead>
                <tbody>
                  {reports.cancellations.map((c) => (
                    <tr key={c.resourceId}>
                      <td>{c.resourceName}</td>
                      <td>{c.cancelled}</td>
                      <td>{c.total}</td>
                      <td>{c.ratePct}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <p><strong>OVERALL: {reports.cancellations[0].overallRatePct}%</strong></p>
            </>
          )}
        </>
      )}
    </div>
  );
}
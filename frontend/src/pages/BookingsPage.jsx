import { useEffect, useState } from 'react';
import { api } from '../api';
import Dialog from '../components/Dialog';
import { formatRange, seatsLabel } from '../utils';

export default function BookingsPage({ currentUserId, isAdmin, users }) {
  const [bookings, setBookings] = useState([]);
  const [resources, setResources] = useState([]);
  const [message, setMessage] = useState(null);
  const [pending, setPending] = useState(null);   // the booking waiting for confirmation
  const [outcome, setOutcome] = useState(null);   // the result popup
  const [view, setView] = useState('mine');   // 'mine' or 'all'
  function load() {
    Promise.all([api('/api/bookings'), api('/api/resources')])
      .then(([bookingData, resourceData]) => {
        setBookings(bookingData);
        setResources(resourceData);
      })
      .catch((e) => setMessage({ type: 'error', text: e.message }));
  }

  useEffect(load, []);

  const resourceName = (id) => resources.find((r) => r.resourceId === id)?.name ?? id;
  const capacityOf = (id) => resources.find((r) => r.resourceId === id)?.capacity ?? 0;
  const userName = (id) => users.find((u) => u.userId === id)?.name ?? id;
  const visibleBookings = view === 'mine'
    ? bookings.filter((b) => b.userId === currentUserId)
    : bookings;
  // 'open' = can cancel now, 'closed' = cutoff passed, 'ended' = over, 'none' = not yours
  function cancelState(b) {
    if (b.status !== 'CONFIRMED') return 'none';
    if (!isAdmin && b.userId !== currentUserId) return 'none';
    const now = Date.now();
    if (new Date(b.endTime).getTime() <= now) return 'ended';
    if (!isAdmin && now > new Date(b.startTime).getTime() - 60 * 60 * 1000) return 'closed';
    return 'open';
  }

  async function confirmCancel() {
    const booking = pending;
    setPending(null);
    try {
      const result = await api(`/api/bookings/${booking.bookingId}/cancel`, { method: 'POST' });
      setOutcome({
        tone: 'ok',
        title: 'Booking cancelled',
        text: `${resourceName(booking.resourceId)}, ${formatRange(booking.startTime, booking.endTime)} `
            + `(booking ${booking.bookingId}) was cancelled.`,
        promoted: result.promotedBookings.map((p) =>
          `${userName(p.userId)} was moved from the waitlist and now has `
          + `${seatsLabel(p.seats, capacityOf(p.resourceId))} (booking ${p.bookingId})`),
      });
    } catch (e) {
      setOutcome({ tone: 'error', title: 'Could not cancel', text: e.message, promoted: [] });
    }
    load();
  }

  return (
    <div>
      <h2>Bookings</h2>
      <div className="row">
        <button className={view === 'mine' ? 'tab active' : 'tab'} onClick={() => setView('mine')}>
          My bookings
        </button>
        <button className={view === 'all' ? 'tab active' : 'tab'} onClick={() => setView('all')}>
          All bookings
        </button>
      </div>
      {message && <p className={message.type}>{message.text}</p>}

      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>Resource</th>
            <th>User</th>
            <th>When (IST)</th>
            <th>Seats</th>
            <th>Status</th>
            <th>Series</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {visibleBookings.map((b) => (
            <tr key={b.bookingId} className={b.status === 'CANCELLED' ? 'muted' : ''}>
              <td>{b.bookingId}</td>
              <td>{resourceName(b.resourceId)}</td>
              <td>{userName(b.userId)}</td>
              <td>{formatRange(b.startTime, b.endTime)}</td>
              <td>{seatsLabel(b.seats, capacityOf(b.resourceId))}</td>
              <td>{b.status}</td>
              <td>{b.recurrenceId ? `#${b.recurrenceId}` : '-'}</td>
              <td>
                {cancelState(b) === 'open' && (
                  <button onClick={() => setPending(b)}>Cancel</button>
                )}
                {cancelState(b) === 'closed' && (
                  <span className="muted">Cancellation closed</span>
                )}
                {cancelState(b) === 'ended' && <span className="muted">Ended</span>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {visibleBookings.length === 0 && (
        <p className="muted">
          {view === 'mine' ? 'You have no bookings yet.' : 'There are no bookings yet.'}
        </p>
      )}
      {pending && (
        <Dialog
          title="Cancel this booking?"
          tone="warn"
          actions={
            <>
              <button onClick={() => setPending(null)}>Keep booking</button>
              <button className="danger" onClick={confirmCancel}>Yes, cancel it</button>
            </>
          }
        >
          <p><strong>{resourceName(pending.resourceId)}</strong></p>
          <p>
            {formatRange(pending.startTime, pending.endTime)} |{' '}
            {seatsLabel(pending.seats, capacityOf(pending.resourceId))}
          </p>
          <p>Booked by {userName(pending.userId)}</p>
          <p>If people are waiting for it, they will be promoted automatically.</p>
        </Dialog>
      )}

      {outcome && (
        <Dialog
          title={outcome.title}
          tone={outcome.tone}
          actions={<button onClick={() => setOutcome(null)}>OK</button>}
        >
          <p>{outcome.text}</p>
          {outcome.promoted.map((line) => (
            <p key={line} className="promoted">AUTO-PROMOTED: {line}</p>
          ))}
        </Dialog>
      )}
    </div>
  );
}
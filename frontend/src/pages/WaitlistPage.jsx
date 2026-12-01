import { useEffect, useState } from 'react';
import { api } from '../api';
import { formatRange, toIso, tomorrow } from '../utils';
import SeatsInput from '../components/SeatsInput';

export default function WaitlistPage({ currentUserId, users, role, maxDate }) {
  const [resources, setResources] = useState([]);
  const [resourceId, setResourceId] = useState('');
  const [date, setDate] = useState(tomorrow());
  const [startTime, setStartTime] = useState('10:00');
  const [endTime, setEndTime] = useState('12:00');
  const [seats, setSeats] = useState(role === 'STUDENT' ? '1' : '');   // '' = whole room
  const capacity = resources.find((r) => String(r.resourceId) === resourceId)?.capacity ?? 1;
  const [entries, setEntries] = useState([]);
  const [message, setMessage] = useState(null);

  useEffect(() => {
    api('/api/resources?activeOnly=true')
      .then((data) => {
        setResources(data);
        if (data.length > 0) setResourceId(String(data[0].resourceId));
      })
      .catch((e) => setMessage({ type: 'error', text: e.message }));
  }, []);

  function loadEntries() {
    if (!resourceId) return;
    api(`/api/resources/${resourceId}/waitlist`)
      .then(setEntries)
      .catch((e) => {
        setEntries([]);
        setMessage({ type: 'error', text: e.message });
      });
  }

  useEffect(loadEntries, [resourceId]);

  const userName = (id) => users.find((u) => u.userId === id)?.name ?? id;

  async function join(event) {
    event.preventDefault();
    setMessage(null);
    try {
      const entry = await api('/api/waitlist', {
        method: 'POST',
        body: JSON.stringify({
          resourceId: Number(resourceId),
          startTime: toIso(date, startTime),
          endTime: toIso(date, endTime),
          seats: seats === '' ? null : Number(seats),
        }),
      });
      setMessage({ type: 'ok', text: `ADDED to waitlist. Waitlist id ${entry.waitlistId}` });
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
    loadEntries();
  }

  return (
    <div>
      <h2>Waitlist</h2>

      <form className="row" onSubmit={join}>
        <select value={resourceId} onChange={(e) => setResourceId(e.target.value)}>
          {resources.map((r) => (
            <option key={r.resourceId} value={r.resourceId}>{r.name}</option>
          ))}
        </select>
        <input type="date" value={date} onChange={(e) => setDate(e.target.value)} />
        <label>
          Start <input type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} />
        </label>
        <label>
          End <input type="time" value={endTime} onChange={(e) => setEndTime(e.target.value)} />
        </label>
        <SeatsInput role={role} capacity={capacity} value={seats} onChange={setSeats} />
        <button type="submit" disabled={!currentUserId}>Join waitlist</button>
      </form>

      {message && <p className={message.type}>{message.text}</p>}

      <h3>Waiting for this resource (oldest first)</h3>
      {entries.length === 0 && <p className="muted">Nobody is waiting for this resource.</p>}
      {entries.length > 0 && (
        <table>
          <thead>
            <tr><th>#</th><th>User</th><th>Slot (IST)</th><th>Seats</th><th>Status</th></tr>
          </thead>
          <tbody>
            {entries.map((e) => (
              <tr key={e.waitlistId}>
                <td>{e.waitlistId}</td>
                <td>{userName(e.userId)}</td>
                <td>{formatRange(e.start, e.end)}</td>
                <td>{e.seats}</td>
                <td>{e.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
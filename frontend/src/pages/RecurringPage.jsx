import { useEffect, useState } from 'react';
import { api } from '../api';
import { dateOf, tomorrow, today } from '../utils';
import SeatsInput from '../components/SeatsInput';
import ResourceSelect from '../components/ResourceSelect';

export default function RecurringPage({ currentUserId, role, maxDate }) {
  const [resources, setResources] = useState([]);
  const [form, setForm] = useState({
    resourceId: '',
    firstDate: tomorrow(),
    startTime: '14:00',
    endTime: '16:00',
    weeks: 4,
    seats: role === 'STUDENT' ? '1' : '',
  });
    const capacity =
    resources.find((r) => String(r.resourceId) === form.resourceId)?.capacity ?? 1;
  const [result, setResult] = useState(null);
  const [message, setMessage] = useState(null);

  useEffect(() => {
    api('/api/resources?activeOnly=true')
      .then((data) => {
        setResources(data);
        if (data.length > 0) setForm((f) => ({ ...f, resourceId: String(data[0].resourceId) }));
      })
      .catch((e) => setMessage({ type: 'error', text: e.message }));
  }, []);

  function change(field, value) {
    setForm({ ...form, [field]: value });
  }

  async function submit(event) {
    event.preventDefault();
    setMessage(null);
    setResult(null);
    try {
      const data = await api('/api/bookings/recurring', {
        method: 'POST',
        body: JSON.stringify({
          resourceId: Number(form.resourceId),
          firstDate: form.firstDate,
          startTime: form.startTime,
          endTime: form.endTime,
          weeks: Number(form.weeks),
          seats: form.seats === '' ? null : Number(form.seats),
        }),
      });
      setResult(data);
      setMessage({
        type: 'ok',
        text: `BOOKED ${data.bookings.length} weekly bookings. Recurrence id ${data.recurrenceId}`,
      });
    } catch (e) {
      if (e.status === 409 && e.body?.failedDates) {
        // The whole series was rolled back by the backend
        setResult(e.body);
        setMessage({ type: 'error', text: 'These dates failed:' });
      } else {
        const details = e.fieldErrors ? ' (' + Object.values(e.fieldErrors).join(', ') + ')' : '';
        setMessage({ type: 'error', text: e.message + details });
      }
    }
  }

  return (
    <div>
      <h2>Book weekly (recurring)</h2>

      <form className="row" onSubmit={submit}>
        <ResourceSelect resources={resources} value={form.resourceId}
                        onChange={(v) => change('resourceId', v)} />
        <label>
          First date{' '}
          <input type="date" min={today()} max={maxDate} value={form.firstDate} onChange={(e) => change('firstDate', e.target.value)} />
        </label>
        <label>
          Start{' '}
          <input type="time" value={form.startTime} onChange={(e) => change('startTime', e.target.value)} />
        </label>
        <label>
          End{' '}
          <input type="time" value={form.endTime} onChange={(e) => change('endTime', e.target.value)} />
        </label>
        <label>
          Weeks{' '}
          <input type="number" className="narrow" value={form.weeks} onChange={(e) => change('weeks', e.target.value)}/>
        </label>
          <SeatsInput
          role={role}
          capacity={capacity}
          value={form.seats}
          onChange={(v) => change('seats', v)}
        />
        <button type="submit" disabled={!currentUserId}>Book weekly</button>
      </form>

      {message && <p className={message.type}>{message.text}</p>}

      {result && result.committed && (
        <ul>
          {result.bookings.map((b) => (
            <li key={b.bookingId}>booking {b.bookingId} on {dateOf(b.startTime)}</li>
          ))}
        </ul>
      )}

      {result && !result.committed && (
        <ul>
          {result.failedDates.map((f) => (
            <li key={f.date} className="error">{f.date} - {f.reason}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
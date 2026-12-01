import { useEffect, useState } from 'react';
import { api } from '../api';
import SeatsInput from '../components/SeatsInput';
import { addHours, seatsLabel, timeOf, toIso, tomorrow, today} from '../utils';
import ResourceSelect from '../components/ResourceSelect';

export default function BookPage({ currentUserId, role, maxDate }) {
  const [resources, setResources] = useState([]);
  const [resourceId, setResourceId] = useState('');
  const [date, setDate] = useState(tomorrow());
  const [seats, setSeats] = useState(role === 'STUDENT' ? '1' : '');   // '' = whole room
  const [slots, setSlots] = useState([]);
  const [startTime, setStartTime] = useState('10:00');
  const [endTime, setEndTime] = useState('11:00');
  const [message, setMessage] = useState(null);

  const resource = resources.find((r) => String(r.resourceId) === resourceId);
  const capacity = resource?.capacity ?? 1;
  const seatsWanted = seats === '' ? capacity : Math.max(1, Number(seats) || 1);

  useEffect(() => {
    api('/api/resources?activeOnly=true')
      .then((data) => {
        setResources(data);
        if (data.length > 0) setResourceId(String(data[0].resourceId));
      })
      .catch((e) => setMessage({ type: 'error', text: e.message }));
  }, []);

  function loadSlots() {
    if (!resourceId || !date) return;
    api(`/api/resources/${resourceId}/slots?date=${date}&seats=${seatsWanted}`)
      .then((data) => {
        setSlots(data);
      })
      .catch((e) => {
        setSlots([]);
        setMessage({ type: 'error', text: e.message });
      });
  }

  // Search again when the resource, date or number of seats changes
  useEffect(loadSlots, [resourceId, date, seatsWanted, capacity]);

  function pickSlot(slot) {
    const start = timeOf(slot.start);
    setStartTime(start);
    setEndTime(addHours(start, 1, timeOf(slot.end)));
  }

  async function book(event) {
    event.preventDefault();
    setMessage(null);
    try {
      const booking = await api('/api/bookings', {
        method: 'POST',
        body: JSON.stringify({
          resourceId: Number(resourceId),
          startTime: toIso(date, startTime),
          endTime: toIso(date, endTime),
          seats: seats === '' ? null : Number(seats),
        }),
      });
      setMessage({
        type: 'ok',
        text: `Booked ${resource.name}: ${capacity > 1 ? seatsLabel(booking.seats, capacity) + ', ' : ''}${startTime} - ${endTime}. Booking id ${booking.bookingId}`,
      });
    } catch (e) {
      // 409 = PostgreSQL rejected it because not enough seats were free
      const prefix = e.status === 409 ? 'CONFLICT: ' : '';
      setMessage({ type: 'error', text: prefix + e.message });
    }
    loadSlots();
  }

  return (
    <div>
      <h2>Book a resource</h2>
      <p className="page-sub">Pick a resource and date, choose a free slot, then confirm your times.</p>

      <div className="row">
        <ResourceSelect resources={resources} value={resourceId} onChange={setResourceId} />
        <input type="date" min={today()} max={maxDate} value={date} onChange={(e) => setDate(e.target.value)} />
        <SeatsInput role={role} capacity={capacity} value={seats} onChange={setSeats} />
      </div>

      <h3>Free slots{capacity > 1 ? ` for ${seatsLabel(seatsWanted, capacity)}` : ''} (click one)</h3>
      {slots.length === 0 && <p className="muted">No free slots on this date.</p>}
      <div className="row slots">
        {slots.map((s) => (
          <button
            key={s.start}
            className={timeOf(s.start) === startTime ? 'slot selected' : 'slot'}
            onClick={() => pickSlot(s)}
          >
            <span className="slot-time">{timeOf(s.start)} - {timeOf(s.end)}</span>
            <span className="slot-free">{s.seatsFree} free</span>
          </button>
        ))}
      </div>

      <h3>Booking</h3>
      <form className="row" onSubmit={book}>
        <label>
          Start <input type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} />
        </label>
        <label>
          End <input type="time" value={endTime} onChange={(e) => setEndTime(e.target.value)} />
        </label>
        <button type="submit" disabled={!currentUserId}>Book</button>
      </form>

      {message && <p className={message.type}>{message.text}</p>}
    </div>
  );
}
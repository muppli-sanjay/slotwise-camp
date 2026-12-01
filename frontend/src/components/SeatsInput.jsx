// Same formula as the backend: a student may book at most min(10, half the capacity)
export function maxSeatsFor(role, capacity) {
  return role === 'STUDENT' ? Math.min(10, Math.max(1, Math.floor(capacity / 2))) : capacity;
}

// value '' = the whole room (staff and admin only), otherwise a number as text
export default function SeatsInput({ role, capacity, value, onChange }) {
  if (capacity === 1) return null;   // an item has one unit, nothing to choose
  const canBookWholeRoom = role !== 'STUDENT';
  const wholeRoom = canBookWholeRoom && value === '';
  const max = maxSeatsFor(role, capacity);

  return (
    <span className="row">
      {canBookWholeRoom && (
        <label>
          <input
            type="checkbox"
            checked={wholeRoom}
            onChange={(e) => onChange(e.target.checked ? '' : '1')}
          />{' '}
          Whole room
        </label>
      )}
      {!wholeRoom && (
        <label>
          Seats{' '}
          <input
            type="number"
            className="narrow"
            min="1"
            max={max}
            value={value}
            onChange={(e) => onChange(e.target.value)}
          />{' '}
          (max {max})
        </label>
      )}
    </span>
  );
}
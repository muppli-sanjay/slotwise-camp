import { capacityLabel } from '../utils';

export default function ResourceSelect({ resources, value, onChange }) {
  const selected = resources.find((r) => String(r.resourceId) === String(value));

  return (
    <span className="row">
      <select value={value} onChange={(e) => onChange(e.target.value)}>
        {resources.map((r) => (
          <option key={r.resourceId} value={r.resourceId}>{r.name}</option>
        ))}
      </select>
      {selected && (
        <span className="chip">
          {selected.type} &middot; {capacityLabel(selected.capacity)}
        </span>
      )}
    </span>
  );
}
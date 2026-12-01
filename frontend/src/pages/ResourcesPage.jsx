import { useEffect, useState } from 'react';
import { api } from '../api';

export default function ResourcesPage() {
  const [resources, setResources] = useState([]);
  const [form, setForm] = useState({ name: '', type: 'LAB', capacity: 30 });
  const [message, setMessage] = useState(null);

  function load() {
    api('/api/resources')
      .then(setResources)
      .catch((e) => setMessage({ type: 'error', text: e.message }));
  }

  useEffect(load, []);

  async function addResource(event) {
    event.preventDefault();
    try {
      const saved = await api('/api/resources', {
        method: 'POST',
        body: JSON.stringify({ ...form, capacity: Number(form.capacity) }),
      });
      setMessage({ type: 'ok', text: `Added "${saved.name}"` });
      setForm({ name: '', type: 'LAB', capacity: 30 });
      load();
    } catch (e) {
      const details = e.fieldErrors ? ' (' + Object.values(e.fieldErrors).join(', ') + ')' : '';
      setMessage({ type: 'error', text: e.message + details });
    }
  }

  async function toggle(resource) {
    try {
      await api(`/api/resources/${resource.resourceId}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !resource.active }),
      });
      load();
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  return (
    <div>
      <h2>Resources</h2>
      {message && <p className={message.type}>{message.text}</p>}

      <form className="row" onSubmit={addResource}>
        <input
          placeholder="Name"
          value={form.name}
          onChange={(e) => setForm({ ...form, name: e.target.value })}
        />
        <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
          <option>LAB</option>
          <option>HALL</option>
          <option>TURF</option>
          <option>EQUIPMENT</option>
          <option>BOOK</option>
        </select>
        <input type="number" min="1"value={form.capacity} onChange={(e) => setForm({ ...form, capacity: e.target.value })} />
        <button type="submit">Add resource</button>
      </form>

      <table>
        <thead>
          <tr>
            <th>ID</th><th>Name</th><th>Type</th><th>Capacity</th><th>Status</th><th></th>
          </tr>
        </thead>
        <tbody>
          {resources.map((r) => (
            <tr key={r.resourceId} className={r.active ? '' : 'muted'}>
              <td>{r.resourceId}</td>
              <td>{r.name}</td>
              <td>{r.type}</td>
              <td>{r.capacity}</td>
              <td>{r.active ? 'Active' : 'Inactive'}</td>
              <td>
                <button onClick={() => toggle(r)}>{r.active ? 'Deactivate' : 'Activate'}</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
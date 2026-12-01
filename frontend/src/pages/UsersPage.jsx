import { useEffect, useState } from 'react';
import { api } from '../api';
import Dialog from '../components/Dialog';

const EMPTY_FORM = { name: '', email: '', role: 'STUDENT', password: '' };

function errorText(e) {
  const details = e.fieldErrors ? ' (' + Object.values(e.fieldErrors).join(', ') + ')' : '';
  return e.message + details;
}

export default function UsersPage({ currentUserId }) {
  const [users, setUsers] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [message, setMessage] = useState(null);
  const [target, setTarget] = useState(null);        // the user whose password is being set
  const [newPassword, setNewPassword] = useState('');
  const [dialogError, setDialogError] = useState('');

  function load() {
    api('/api/users')
      .then(setUsers)
      .catch((e) => setMessage({ type: 'error', text: e.message }));
  }

  useEffect(load, []);

  async function createUser(event) {
    event.preventDefault();
    setMessage(null);
    if (form.password.length < 8) {
      setMessage({ type: 'error', text: 'Password must be at least 8 characters.' });
      return;
    }
    try {
      const saved = await api('/api/users', {
        method: 'POST',
        body: JSON.stringify({
          name: form.name,
          email: form.email,
          role: form.role,
          password: form.password,
        }),
      });
      setMessage({ type: 'ok', text: `Created ${saved.name} (${saved.role}). They can log in now.` });
      setForm(EMPTY_FORM);
      load();
    } catch (e) {
      setMessage({ type: 'error', text: errorText(e) });
    }
  }

  function openPasswordDialog(user) {
    setTarget(user);
    setNewPassword('');
    setDialogError('');
  }

  function closePasswordDialog() {
    setTarget(null);
    setNewPassword('');
    setDialogError('');
  }

  async function savePassword(event) {
    event.preventDefault();
    if (newPassword.length < 8) {
      setDialogError('Password must be at least 8 characters.');
      return;
    }
    try {
      await api(`/api/users/${target.userId}/password`, {
        method: 'PUT',
        body: JSON.stringify({ password: newPassword }),
      });
      setMessage({ type: 'ok', text: `Password updated for ${target.name}.` });
      closePasswordDialog();
    } catch (e) {
      setDialogError(errorText(e));
    }
  }

  return (
    <div>
      <h2>Users</h2>
      <p className="page-sub">Create accounts and set or reset passwords. Only admins can see this page.</p>

      {message && <p className={message.type}>{message.text}</p>}

      <h3>Add a user</h3>
      {/* autoComplete values stop the browser from filling in the saved admin login here */}
      <form className="row" onSubmit={createUser} autoComplete="off">
        <input
          name="new-user-name"
          autoComplete="off"
          placeholder="Full name"
          value={form.name}
          onChange={(e) => setForm({ ...form, name: e.target.value })}
        />
        <input
          type="email"
          name="new-user-email"
          autoComplete="off"
          placeholder="Email"
          value={form.email}
          onChange={(e) => setForm({ ...form, email: e.target.value })}
        />
        <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
          <option>STUDENT</option>
          <option>STAFF</option>
          <option>ADMIN</option>
        </select>
        <input
          type="password"
          name="new-user-password"
          autoComplete="new-password"
          placeholder="Password (min 8 characters)"
          value={form.password}
          onChange={(e) => setForm({ ...form, password: e.target.value })}
        />
        <button type="submit">Create user</button>
      </form>

      <h3>All users</h3>
      <table>
        <thead>
          <tr>
            <th>ID</th><th>Name</th><th>Email</th><th>Role</th><th></th>
          </tr>
        </thead>
        <tbody>
          {users.map((u) => (
            <tr key={u.userId}>
              <td>{u.userId}</td>
              <td>{u.name}{u.userId === currentUserId ? ' (you)' : ''}</td>
              <td>{u.email}</td>
              <td><span className={`role role-${u.role.toLowerCase()}`}>{u.role}</span></td>
              <td>
                <button onClick={() => openPasswordDialog(u)}>Set password</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {target && (
        <Dialog
          title={`Set password for ${target.name}`}
          actions={
            <>
              <button onClick={closePasswordDialog}>Cancel</button>
              <button type="submit" form="password-form">Save password</button>
            </>
          }
        >
          <form id="password-form" onSubmit={savePassword} autoComplete="off">
            <p>{target.email}</p>
            <input
              type="password"
              name="reset-password"
              autoComplete="new-password"
              autoFocus
              style={{ width: '100%' }}
              placeholder="New password (min 8 characters)"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
            />
          </form>
          <p className="muted">
            The old password stops working at once. Sessions the user already has stay valid until they expire.
          </p>
          {dialogError && <p className="error">{dialogError}</p>}
        </Dialog>
      )}
    </div>
  );
}
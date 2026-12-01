import { useState } from 'react';
import { api } from '../api';

export default function LoginPage({ onLogin, notice }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    setError('');
    try {
      const data = await api('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
      });
      onLogin(data);
    } catch (e) {
      const details = e.fieldErrors ? ' (' + Object.values(e.fieldErrors).join(', ') + ')' : '';
      setError(e.message + details);
    }
  }

  return (
    <div className="login-page">
      <form className="login-card" onSubmit={submit}>
        <img src="/logo.png" alt="SlotWise-Camp: Smart Slots. Seamless Campus." className="login-logo" />
        <h2>Log in</h2>
        <p className="login-sub">Use your campus account to book labs, halls and equipment.</p>
        {notice && <p className="error">{notice}</p>}

        <label className="field">
          <span>Email</span>
          <input
            type="email"
            placeholder="you@campus.edu"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </label>
        <label className="field">
          <span>Password</span>
          <input
            type="password"
            placeholder="Your password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>

        <button type="submit">Log in</button>
        {error && <p className="error">{error}</p>}

        <p className="hint">
          Demo accounts (password <strong>Campus@123</strong>):<br />
          ravi@campus.edu (ADMIN), meena@campus.edu (STAFF), aarav@campus.edu (STUDENT)
        </p>
      </form>
    </div>
  );
}
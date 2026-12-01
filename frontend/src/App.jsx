import { useCallback, useEffect, useState } from 'react';
import { api, setApiToken, setUnauthorizedHandler, setWriteHandler } from './api';
import RulesPanel from './components/RulesPanel';
import UsageBar from './components/UsageBar';
import AboutPage from './pages/AboutPage';
import BookPage from './pages/BookPage';
import BookingsPage from './pages/BookingsPage';
import LoginPage from './pages/LoginPage';
import RecurringPage from './pages/RecurringPage';
import ReportsPage from './pages/ReportsPage';
import ResourcesPage from './pages/ResourcesPage';
import UsersPage from './pages/UsersPage';
import WaitlistPage from './pages/WaitlistPage';
import './App.css';
import Logo from './components/Logo';

const TABS = ['Resources', 'Users', 'Book', 'Recurring', 'Waitlist', 'Bookings', 'Reports', 'About'];
const ADMIN_TABS = ['Resources', 'Users', 'Reports'];

export default function App() {
  const [session, setSession] = useState(null);   // { token, userId, name, role } or null
  const [users, setUsers] = useState([]);
  const [rules, setRules] = useState(null);
  const [tab, setTab] = useState('Book');
  const [notice, setNotice] = useState('');

  const refreshRules = useCallback(() => {
    api('/api/rules').then(setRules).catch(() => {});
  }, []);

  useEffect(() => {
    // An expired or invalid token sends the user back to the login page
    setUnauthorizedHandler(() => {
      setApiToken(null);
      setSession(null);
      setUsers([]);
      setRules(null);
      setNotice('Your session expired. Please log in again.');
    });
    // Every successful booking, cancel or similar action refreshes the counter
    setWriteHandler(refreshRules);
  }, [refreshRules]);

  useEffect(() => {
    if (!session) return;
    api('/api/users').then(setUsers).catch(() => setUsers([]));
    refreshRules();
  }, [session, refreshRules]);

  function handleLogin(data) {
    setApiToken(data.token);   // set before any page loads, so its calls carry the token
    setNotice('');
    setTab('Book');
    setSession(data);
  }

  function logout() {
    setApiToken(null);
    setSession(null);
    setUsers([]);
    setRules(null);
    setNotice('');
  }

  if (!session) {
    return <LoginPage onLogin={handleLogin} notice={notice} />;
  }

  const isAdmin = session.role === 'ADMIN';
  const visibleTabs = TABS.filter((t) => isAdmin || !ADMIN_TABS.includes(t));
  const activeTab = visibleTabs.includes(tab) ? tab : 'Book';
  const maxDate = rules?.lastBookableDate;

  return (
    <div className="app">
      <header className="topbar">
        <div className="topbar-inner">
          <Logo size={40} />
          <div className="userbox">
            <UsageBar rules={rules} />
            <span className="user">
              <span className="avatar">{session.name.charAt(0).toUpperCase()}</span>
              <span className="user-name">{session.name}</span>
              <span className={`role role-${session.role.toLowerCase()}`}>{session.role}</span>
            </span>
            <button onClick={logout}>Log out</button>
          </div>
        </div>
      </header>

      <main className="container">
        <nav className="tabs">
          {visibleTabs.map((t) => (
            <button
              key={t}
              className={t === activeTab ? 'tab active' : 'tab'}
              onClick={() => setTab(t)}
            >
              {t}
            </button>
          ))}
        </nav>

        <section className="page">
          {activeTab === 'Resources' && <ResourcesPage />}
          {activeTab === 'Users' && <UsersPage currentUserId={session.userId} />}
          {activeTab === 'Book' && (
            <BookPage currentUserId={session.userId} role={session.role} maxDate={maxDate} />
          )}
          {activeTab === 'Recurring' && (
            <RecurringPage currentUserId={session.userId} role={session.role} maxDate={maxDate} />
          )}
          {activeTab === 'Waitlist' && (
            <WaitlistPage currentUserId={session.userId} users={users}
                          role={session.role} maxDate={maxDate} />
          )}
          {activeTab === 'Bookings' && (
            <BookingsPage currentUserId={session.userId} isAdmin={isAdmin} users={users} />
          )}
          {activeTab === 'Reports' && <ReportsPage />}
          {activeTab === 'About' && <AboutPage />}
        </section>

        {activeTab !== 'About' && <RulesPanel rules={rules} />}
      </main>

      <footer className="site-footer">
        <div className="footer-inner">
          <span className="footer-brand">SlotWise-Camp</span>
          <span>Smart Slots. Seamless Campus.</span>
        </div>
      </footer>
    </div>
  );
}
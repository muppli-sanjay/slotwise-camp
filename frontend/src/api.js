const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';

// The login token is kept in memory only. A page refresh means logging in again.
let token = null;
let onUnauthorized = null;
let onWrite = null;

export function setApiToken(newToken) {
  token = newToken;
}

// Called when a logged-in user's token is rejected (for example it expired)
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

// Called after every successful write (not login), so the usage counter refreshes
export function setWriteHandler(handler) {
  onWrite = handler;
}

export async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_URL}${path}`, { ...options, headers });

  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    if (response.status === 401 && token && onUnauthorized
        && data?.message === 'Missing, invalid or expired token') {
      onUnauthorized();
    }
    const error = new Error(data?.message ?? `Request failed (${response.status})`);
    error.status = response.status;
    error.fieldErrors = data?.fieldErrors;
    error.body = data;   // for example the failedDates of a recurring booking
    throw error;
  }

  const method = (options.method ?? 'GET').toUpperCase();
  if (onWrite && method !== 'GET' && !path.startsWith('/api/auth')) {
    onWrite();
  }
  return data;
}
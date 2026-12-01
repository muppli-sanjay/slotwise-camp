const ZONE = 'Asia/Kolkata';

export function today() {
  return dateOf(new Date().toISOString());
}

// "2026-12-05T04:30:00Z" -> "10:00" (campus time)
export function timeOf(iso) {
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: ZONE, hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
  }).format(new Date(iso));
}

// "2026-12-05T04:30:00Z" -> "2026-12-05" (campus date)
export function dateOf(iso) {
  return new Intl.DateTimeFormat('en-CA', { timeZone: ZONE }).format(new Date(iso));
}

// ("2026-12-05", "10:00") -> "2026-12-05T10:00:00+05:30", the format the API expects
export function toIso(date, time) {
  return `${date}T${time}:00+05:30`;
}

export function formatRange(start, end) {
  return `${dateOf(start)}  ${timeOf(start)} - ${timeOf(end)}`;
}

export function tomorrow() {
  return dateOf(new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString());
}

// Adds hours to an "HH:mm" string, never going past maxTime ("HH:mm")
export function addHours(time, hours, maxTime) {
  const [h, m] = time.split(':').map(Number);
  const result = `${String(Math.min(h + hours, 23)).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
  return result > maxTime ? maxTime : result;
}

// 40 of 40 -> "whole room", 5 of 40 -> "5 seats", an item -> "1 item"
export function seatsLabel(seats, capacity) {
  if (capacity === 1) return '1 item';
  if (seats === capacity) return 'whole room';
  return `${seats} seat${seats === 1 ? '' : 's'}`;
}

// 40 -> "40 seats", 1 -> "single item"
export function capacityLabel(capacity) {
  return capacity === 1 ? 'single item' : `capacity ${capacity} seats`;
}
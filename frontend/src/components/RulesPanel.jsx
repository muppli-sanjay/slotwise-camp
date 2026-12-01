export default function RulesPanel({ rules }) {
  if (!rules) return null;

  const isStudent = rules.role === 'STUDENT';
  const isStaff = rules.role === 'STAFF';
  const roleName = isStudent ? 'Student' : isStaff ? 'Staff' : 'Admin';

  const roleNotes = [];
  if (isStudent) {
    roleNotes.push('Contact Staff to book a whole hall or room.');
  }
  if (isStaff) {
    roleNotes.push('Contact Admin for bookings above your limit, if it is necessary.');
  }
  if (rules.dailyLimit !== null) {
    roleNotes.push(`${roleName}'s daily limit: ${rules.dailyLimit} bookings per day.`);
    roleNotes.push(`${roleName}'s monthly limit: ${rules.monthlyLimit} bookings per month.`);
    roleNotes.push('A weekly recurring series counts as one booking. Cancelled bookings still count.');
  } else {
    roleNotes.push('Admins have no daily or monthly limit. Please book responsibly.');
  }
  if (isStudent) {
    roleNotes.push('Seats: up to 10 per booking, and never more than half of a room.');
  }

  const commonNotes = [
    `A booking can be up to ${rules.maxDurationHours} hours long.`,
    `You can book up to ${rules.advanceDays} days ahead (until ${rules.lastBookableDate}).`,
    rules.role === 'ADMIN'
      ? 'Cancel bookings at least 1 hour before they start (admins can cancel later).'
      : 'Cancel bookings at least 1 hour before they start. After that, only an Admin can cancel.',
  ];

  return (
    <section className="notice">
      <div>
        <h3>For {roleName}s</h3>
        <ul>{roleNotes.map((n) => <li key={n}>{n}</li>)}</ul>
      </div>
      <div>
        <h3>Common Instructions</h3>
        <ul>{commonNotes.map((n) => <li key={n}>{n}</li>)}</ul>
      </div>
    </section>
  );
}
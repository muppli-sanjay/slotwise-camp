export default function UsageBar({ rules }) {
  if (!rules) return null;
  if (rules.dailyLimit === null) {
    return <span className="usage">No booking limits</span>;
  }

  const chip = (label, used, limit, hint) => (
    <span className={used >= limit ? 'usage full' : 'usage'} title={hint}>
      {label} {used}/{limit}
    </span>
  );

  return (
    <>
      {chip('Today', rules.usedToday, rules.dailyLimit,
        'Bookings you made today (any booking date)')}
      {chip('This month', rules.usedThisMonth, rules.monthlyLimit,
        'Bookings you made this month')}
    </>
  );
}
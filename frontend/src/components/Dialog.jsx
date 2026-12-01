export default function Dialog({ title, tone = 'info', actions, children }) {
  return (
    <div className="overlay">
      <div className={`dialog ${tone}`} role="dialog" aria-modal="true">
        <h2>{title}</h2>
        <div className="dialog-body">{children}</div>
        <div className="dialog-actions">{actions}</div>
      </div>
    </div>
  );
}
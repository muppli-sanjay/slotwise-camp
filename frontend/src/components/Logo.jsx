export default function Logo({ size = 40 }) {
  return (
    <span className="brand">
      <img src="/icon.png" alt="SlotWise-Camp" style={{ height: size, width: size }} />
      <span className="brand-name">
        SlotWise-<span className="brand-camp">Camp</span>
      </span>
    </span>
  );
}
export default function StatusBadge({ tone = 'blue', children }) {
  return <span className={`cc-badge cc-badge--${tone}`}>{children}</span>
}

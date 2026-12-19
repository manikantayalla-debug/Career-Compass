export default function ProgressBar({ value = 0, size = 'md', tone = 'blue' }) {
  const clamped = Math.max(0, Math.min(100, Number(value) || 0))
  const trackClass =
    size === 'sm'
      ? 'cc-progress-track cc-progress-track--sm'
      : size === 'lg'
        ? 'cc-progress-track cc-progress-track--lg'
        : 'cc-progress-track'

  const fillClass =
    tone === 'navy'
      ? 'cc-progress-fill cc-progress-fill--navy'
      : 'cc-progress-fill'

  return (
    <div
      className={trackClass}
      role="progressbar"
      aria-valuenow={clamped}
      aria-valuemin={0}
      aria-valuemax={100}
    >
      <div className={fillClass} style={{ width: `${clamped}%` }} />
    </div>
  )
}

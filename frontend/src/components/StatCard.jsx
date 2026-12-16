import ProgressBar from './ProgressBar.jsx'

export default function StatCard({
  label,
  value,
  caption,
  icon,
  accent = false,
  isMediumValue = false,
  progress,
  tall = false,
}) {
  return (
    <div className={`cc-stat-card${tall ? ' cc-stat-card--tall' : ''}`}>
      <div className="cc-stat-top">
        <span className="cc-stat-label">{label}</span>
        {icon && <img src={icon} alt="" className="cc-stat-icon" />}
      </div>

      <p
        className={`cc-stat-value${accent ? ' cc-stat-value--blue' : ''}${
          isMediumValue ? ' cc-stat-value--md' : ''
        }`}
      >
        {value}
      </p>

      {typeof progress === 'number' && (
        <div style={{ margin: '6px 0' }}>
          <ProgressBar value={progress} size="sm" tone="navy" />
        </div>
      )}

      <p className={`cc-stat-caption${tall ? '' : ' cc-stat-caption--md'}`}>
        {caption}
      </p>
    </div>
  )
}

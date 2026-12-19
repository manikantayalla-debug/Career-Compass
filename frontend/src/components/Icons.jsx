const base = {
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 2,
  strokeLinecap: 'round',
  strokeLinejoin: 'round',
  viewBox: '0 0 24 24',
  'aria-hidden': true,
}

export const Compass = () => (
  <svg {...base}>
    <circle cx="12" cy="12" r="10" />
    <path d="M16 8l-2.5 5.5L8 16l2.5-5.5z" fill="currentColor" stroke="none" />
  </svg>
)
export const Eye = () => (
  <svg {...base} strokeWidth="1.7">
    <path d="M2 12s3.5-6.5 10-6.5S22 12 22 12s-3.500 6.500-10 6.500S2 12 2 12z" />
    <circle cx="12" cy="12" r="3" />
  </svg>
)
export const Arrow = () => (
  <svg {...base}>
    <path d="M4 12h16M13 5l7 7-7 7" />
  </svg>
)

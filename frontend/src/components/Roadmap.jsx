// The diagram is a single SVG. All x/y numbers are in the same pixels as the
// 360 x 220 viewBox, so move a card by editing its x and y in STEPS.
const STEPS = [
  {
    num: '01',
    label: 'Skill Assessment',
    x: 47,
    y: 147,
    w: 83,
    h: 52,
    icon: 'plus',
    dot: [88, 199],
  },
  {
    num: '02',
    label: 'Skill Gap Analysis',
    x: 106,
    y: 44,
    w: 89,
    h: 52,
    icon: 'bars',
    dot: [150, 96],
  },
  {
    num: '03',
    label: 'Learning Roadmap',
    x: 184,
    y: 119,
    w: 91,
    h: 51,
    icon: 'trend',
    dot: [229, 170],
  },
  {
    num: '04',
    label: 'Career Readiness',
    x: 240,
    y: 34,
    w: 86,
    h: 51,
    icon: 'check',
    active: true,
    dot: [283, 85],
  },
]

const ICONS = {
  plus: 'M9 4v11M3.500 9.500h11',
  bars: 'M4 14v-5M9 14V4M14 14V7',
  trend: 'M3 13l4-5 3 2 5-6',
  check: 'M4 9.500l3.500 3.500L14 6',
}

const PATH =
  'M78 165 C92 120 112 80 150 75 S195 110 215 135 S260 130 284 92 S305 65 310 60'

export default function Roadmap() {
  return (
    <svg
      className="roadmap"
      viewBox="0 -8 360 228"
      role="img"
      aria-label="Skill Assessment, Skill Gap Analysis, Learning Roadmap, Career Readiness"
    >
      <circle cx="105" cy="85" r="91" fill="none" stroke="#e3edfd" />
      <g stroke="#9bbcf5" fill="none">
        <path d="M75 29h28M89 15v28" />
        <circle cx="89" cy="29" r="6" fill="#fff" />
        <path d="M86 29l2 2 4-4" stroke="#2563eb" />
      </g>

      <path
        d={PATH}
        fill="none"
        stroke="#dbe8fd"
        strokeWidth="10"
        strokeLinecap="round"
      />
      <path
        d={PATH}
        fill="none"
        stroke="#2563eb"
        strokeWidth="2"
        strokeDasharray="7 6"
      />

      {STEPS.map((s) => (
        <g key={s.num}>
          <rect
            className={s.active ? 'card-svg active' : 'card-svg'}
            x={s.x}
            y={s.y}
            width={s.w}
            height={s.h}
            rx="9"
          />
          <circle
            cx={s.x + 19}
            cy={s.y + 18}
            r="11"
            fill={s.active ? '#4d82ee' : '#eef4fe'}
          />
          <path
            d={ICONS[s.icon]}
            transform={`translate(${s.x + 10} ${s.y + 9})`}
            fill="none"
            stroke={s.active ? '#fff' : '#2563eb'}
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
          <text
            x={s.x + 35}
            y={s.y + 17}
            fontSize="6"
            fontWeight="700"
            fill={s.active ? '#fff' : '#2563eb'}
          >
            {s.num}
          </text>
          <text
            x={s.x + 11}
            y={s.y + 36}
            fontSize="7"
            fontWeight="700"
            fill={s.active ? '#fff' : '#17224d'}
          >
            {s.label}
          </text>
          {s.active ? (
            <circle
              cx={s.dot[0]}
              cy={s.dot[1]}
              r="4.500"
              fill="#2563eb"
              stroke="#fff"
              strokeWidth="2.500"
            />
          ) : (
            <circle cx={s.dot[0]} cy={s.dot[1]} r="3.500" fill="#2563eb" />
          )}
        </g>
      ))}
    </svg>
  )
}

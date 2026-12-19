import { Compass } from './Icons.jsx'
import Roadmap from './Roadmap.jsx'

export default function HeroPanel({ title, intro }) {
  return (
    <section className="hero">
      <div className="brand">
        <span className="logo">
          <Compass />
        </span>
        Career Compass
      </div>

      <div className="hero-body">
        <p className="eyebrow">AI-Driven Learning Platform</p>
        <h1>{title}</h1>
        {intro && <p className="intro">{intro}</p>}
        <Roadmap />
      </div>

      <p className="tagline">
        Designed to help every learner move forward with confidence.
      </p>
    </section>
  )
}

import HeroPanel from './HeroPanel.jsx'

// Shared design: blue panel on the left, the page's form on the right
export default function AuthLayout({ title, intro, children }) {
  return (
    <main className="page">
      <HeroPanel title={title} intro={intro} />
      <section className="auth">
        {children}
        <footer>© 2026 Career Compass. All rights reserved.</footer>
      </section>
    </main>
  )
}

import type { PropsWithChildren } from 'react'
import { Link } from 'react-router'

export function AuthFrame({ eyebrow, title, description, children }: PropsWithChildren<{
  eyebrow: string
  title: string
  description: string
}>) {
  return <main className="auth-page">
    <section className="auth-brand-panel">
      <Link to="/" className="auth-brand"><span className="brand-mark">N</span><span>Nexa<span>Services</span></span></Link>
      <div className="auth-brand-panel__content"><span className="eyebrow">A clearer way to work</span>
        <h1>Service that keeps your business moving.</h1>
        <p>Manage your account, documents and support in one calm, connected workspace.</p>
      </div>
      <span className="auth-brand-panel__foot">A secure business services portal</span>
    </section>
    <section className="auth-form-panel"><div className="auth-form-panel__inner">
      <Link to="/" className="auth-mobile-brand"><span className="brand-mark">N</span>Nexa Services</Link>
      <span className="eyebrow">{eyebrow}</span><h2>{title}</h2><p className="auth-description">{description}</p>
      {children}
    </div></section>
  </main>
}

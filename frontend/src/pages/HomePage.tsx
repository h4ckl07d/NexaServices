import { ArrowRight, CircleCheck, FileText, Headset, ShieldCheck } from 'lucide-react'
import { Link } from 'react-router'
import { useAuth } from '../providers/auth-context'
import { getWorkspacePath } from '../utils/workspace'

export function HomePage() {
  const { user, status } = useAuth()
  return <main className="landing-page">
    <header className="landing-nav page-container"><Link to="/" className="landing-brand"><span className="brand-mark">N</span>
      <span>Nexa<span>Services</span></span></Link>
      <nav aria-label="Main menu"><a href="#services">Services</a><a href="#approach">Our approach</a>
        {user ? <Link className="button button--primary landing-nav__cta" to={getWorkspacePath(user.roles)}>Open workspace <ArrowRight size={16} /></Link>
          : <><Link to="/login" className="landing-nav__login">Sign in</Link><Link to="/register" className="button button--primary landing-nav__cta">Get started <ArrowRight size={16} /></Link></>}</nav>
    </header>
    <section className="landing-hero page-container">
      <div className="landing-hero__copy"><span className="eyebrow"><span className="eyebrow-dot" />Business support, made clear</span>
        <h1>Good service makes <em>everything</em> work better.</h1>
        <p>One reliable place for the documents, billing and support your business needs to keep moving.</p>
        <div className="landing-hero__actions"><Link className="button button--primary" to={status === 'authenticated' && user ? getWorkspacePath(user.roles) : '/register'}>
          {status === 'authenticated' ? 'Open your workspace' : 'Create your account'} <ArrowRight size={17} /></Link>
          <Link className="landing-text-link" to="/login">Already a customer? Sign in</Link></div>
        <div className="landing-proof"><span><CircleCheck size={16} /> Clear account overview</span><span><ShieldCheck size={16} /> Secure by design</span></div>
      </div>
      <div className="landing-hero__visual" aria-label="A preview of the business services workspace">
        <div className="preview-card"><div className="preview-card__top"><div><span className="preview-card__label">ACCOUNT OVERVIEW</span><strong>Good morning</strong></div><span className="preview-avatar">JD</span></div>
          <div className="preview-metric"><span>Open balance</span><strong>$2,450.00</strong><small><span className="status-dot" /> 2 invoices due this month</small></div>
          <div className="preview-divider" /><div className="preview-row"><span className="preview-icon preview-icon--blue"><FileText size={17} /></span><span><strong>Service invoice</strong><small>INV-2048 · Due 28 May</small></span><b>$1,250</b></div>
          <div className="preview-row"><span className="preview-icon preview-icon--green"><Headset size={17} /></span><span><strong>Support request</strong><small>Response received today</small></span><span className="preview-status">Updated</span></div>
          <div className="preview-card__foot"><span className="preview-mini-avatars"><i>J</i><i>M</i><i>A</i></span><span>Your team is here to help</span></div>
        </div>
        <div className="floating-note"><span className="floating-note__check"><CircleCheck size={16} /></span><span><strong>Everything in one place</strong><small>Billing, files and support</small></span></div>
        <span className="visual-orbit visual-orbit--one" /><span className="visual-orbit visual-orbit--two" />
      </div>
    </section>
    <section className="landing-services" id="services"><div className="page-container landing-services__inner">
      <div><span className="eyebrow">The essentials, together</span><h2>Less back and forth.<br />More focus on your work.</h2></div>
      <p>Keep everyday service tasks organized with a workspace built around clarity, care and useful information.</p>
      <div className="service-card"><span className="service-card__icon"><FileText size={21} /></span><h3>Account documents</h3><p>Find the files and records you need without searching through old messages.</p></div>
      <div className="service-card"><span className="service-card__icon service-card__icon--green"><Headset size={21} /></span><h3>Responsive support</h3><p>Share a question, follow updates and see the conversation in one place.</p></div>
      <div className="service-card" id="approach"><span className="service-card__icon service-card__icon--sand"><ShieldCheck size={21} /></span><h3>Clear account view</h3><p>Stay up to date on important account activity and service details.</p></div>
    </div></section>
    <footer className="landing-footer page-container"><span className="landing-brand"><span className="brand-mark">N</span><span>Nexa<span>Services</span></span></span>
      <span>Dependable service for the work ahead.</span><span>© 2026 Nexa Services</span></footer>
  </main>
}

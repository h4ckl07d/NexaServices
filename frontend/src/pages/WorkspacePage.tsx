import { ArrowUpRight, Building2, Sparkles } from 'lucide-react'
import { Link } from 'react-router'
import { EmptyState } from '../components/feedback/EmptyState'
import { useAuth } from '../providers/auth-context'
import type { UserRole } from '../types/auth'

const copy: Record<UserRole, { heading: string; description: string; section: string }> = {
  CUSTOMER: { heading: 'Your service workspace', description: 'A clear place to manage the details that keep your business moving.', section: 'Your account' },
  SUPPORT_AGENT: { heading: 'Support workspace', description: 'Keep customer conversations organized and moving forward.', section: 'Your work' },
  ADMIN: { heading: 'Administration', description: 'Keep an eye on service operations and account activity.', section: 'Operations' },
}

export function WorkspacePage({ role }: { role: UserRole }) {
  const { user } = useAuth()
  const page = copy[role]
  const basePath = role === 'SUPPORT_AGENT' ? '/support' : `/${role.toLowerCase()}`
  return <div className="workspace-page">
    <div className="workspace-heading"><div><span className="eyebrow">{page.section}</span><h1>{page.heading}</h1>
      <p>{page.description}</p></div><span className="workspace-heading__icon"><Building2 size={23} /></span></div>
    <section className="welcome-card"><div className="welcome-card__content"><span className="welcome-card__kicker"><Sparkles size={15} /> Your workspace is ready</span>
      <h2>Welcome{user?.firstName ? `, ${user.firstName}` : ''}.</h2><p>Your account is set up. As your service activity grows, the information you need will appear here.</p>
      <Link to={`${basePath}/support`} className="welcome-card__link">Explore your workspace <ArrowUpRight size={16} /></Link>
    </div><div className="welcome-card__art" aria-hidden="true"><span /><span /><span /><i /></div></section>
    <div className="workspace-section-title"><div><span className="eyebrow">A good place to start</span><h2>Stay on top of the details</h2></div>
      <span>Designed to keep things simple</span></div>
    <EmptyState title="Your activity will show up here" description="When there are updates to your account, they will be collected in this space for easy access." />
  </div>
}

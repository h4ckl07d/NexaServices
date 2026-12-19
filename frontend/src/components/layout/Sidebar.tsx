import { NavLink } from 'react-router'
import { Activity, FileText, Headset, LayoutDashboard, ScrollText, Users, X } from 'lucide-react'
import type { UserRole } from '../../types/auth'

const navigation: Record<UserRole, { label: string; path: string; icon: typeof LayoutDashboard }[]> = {
  CUSTOMER: [
    { label: 'Overview', path: '/customer', icon: LayoutDashboard },
    { label: 'Invoices', path: '/customer/invoices', icon: FileText },
    { label: 'Documents', path: '/customer/documents', icon: ScrollText },
    { label: 'Support', path: '/customer/support', icon: Headset },
  ],
  SUPPORT_AGENT: [
    { label: 'Overview', path: '/support', icon: LayoutDashboard },
    { label: 'Ticket queue', path: '/support/tickets', icon: Headset },
    { label: 'Customers', path: '/support/customers', icon: Users },
  ],
  ADMIN: [
    { label: 'Overview', path: '/admin', icon: LayoutDashboard },
    { label: 'Users', path: '/admin/users', icon: Users },
    { label: 'Support tickets', path: '/admin/tickets', icon: Headset },
    { label: 'Audit log', path: '/admin/audit', icon: Activity },
  ],
}

export function Sidebar({ role, mobileOpen, onClose }: {
  role: UserRole
  mobileOpen: boolean
  onClose: () => void
}) {
  return <>
    {mobileOpen && <button className="sidebar-backdrop" onClick={onClose} aria-label="Close navigation" />}
    <aside className={`sidebar ${mobileOpen ? 'sidebar--open' : ''}`}>
      <div className="sidebar__brand"><span className="brand-mark">N</span>
        <span className="brand-name">Nexa<span>Services</span></span>
        <button className="icon-button sidebar__close" onClick={onClose} aria-label="Close menu"><X size={19} /></button>
      </div>
      <div className="sidebar__workspace"><span className="sidebar__workspace-mark">NS</span>
        <span><strong>Nexa Services</strong><small>Business workspace</small></span>
      </div>
      <div className="sidebar__section-label">Workspace</div>
      <nav className="sidebar__nav" aria-label="Main navigation">
        {navigation[role].map(({ label, path, icon: Icon }) => <NavLink key={path} to={path} end={path === `/${role === 'SUPPORT_AGENT' ? 'support' : role.toLowerCase()}`}
          className={({ isActive }) => `sidebar__link ${isActive ? 'sidebar__link--active' : ''}`} onClick={onClose}>
          <Icon size={19} strokeWidth={1.8} /><span>{label}</span>
        </NavLink>)}
      </nav>
      <div className="sidebar__footer"><span className="status-dot" />All systems operational</div>
    </aside>
  </>
}

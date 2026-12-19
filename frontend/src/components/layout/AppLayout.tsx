import { useState } from 'react'
import { Outlet } from 'react-router'
import type { UserRole } from '../../types/auth'
import { Sidebar } from './Sidebar'
import { TopNavigation } from './TopNavigation'

export function AppLayout({ role }: { role: UserRole }) {
  const [mobileOpen, setMobileOpen] = useState(false)
  return <div className="app-shell">
    <Sidebar role={role} mobileOpen={mobileOpen} onClose={() => setMobileOpen(false)} />
    <div className="app-shell__main"><TopNavigation onMenuClick={() => setMobileOpen(true)} />
      <main className="workspace-content"><Outlet /></main>
    </div>
  </div>
}

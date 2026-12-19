import { useState } from 'react'
import { useNavigate } from 'react-router'
import { LogOut, Menu, UserRound } from 'lucide-react'
import { useAuth } from '../../providers/auth-context'
import { useNotifications } from '../../providers/notification-context'
import { Button } from '../forms/Button'

export function TopNavigation({ onMenuClick }: { onMenuClick: () => void }) {
  const { user, logout } = useAuth()
  const { notify } = useNotifications()
  const navigate = useNavigate()
  const [busy, setBusy] = useState(false)
  const name = user ? `${user.firstName} ${user.lastName}` : 'Account'
  const role = user?.roles[0]?.replace('_', ' ').toLowerCase() ?? 'workspace'

  const signOut = async () => {
    setBusy(true)
    try {
      await logout()
      notify('You have signed out.', 'success')
      navigate('/login', { replace: true })
    } catch {
      notify('Your session ended, but the server could not confirm sign out.', 'error')
      navigate('/login', { replace: true })
    } finally {
      setBusy(false)
    }
  }

  return <header className="topbar">
    <div className="topbar__left"><button className="icon-button topbar__menu" onClick={onMenuClick} aria-label="Open navigation"><Menu size={20} /></button>
      <div><span className="topbar__eyebrow">Nexa Services</span><span className="topbar__title">Workspace</span></div></div>
    <div className="topbar__right"><div className="topbar__user-icon"><UserRound size={18} /></div>
      <div className="topbar__user"><strong>{name}</strong><span>{role}</span></div>
      <Button variant="ghost" className="topbar__logout" onClick={signOut} loading={busy} aria-label="Sign out">
        <LogOut size={17} /><span>Sign out</span>
      </Button>
    </div>
  </header>
}

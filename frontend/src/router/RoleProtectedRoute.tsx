import type { PropsWithChildren } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useAuth } from '../providers/auth-context'
import type { UserRole } from '../types/auth'
import { getWorkspacePath } from '../utils/workspace'
import { ErrorState } from '../components/feedback/ErrorState'
import { LoadingState } from '../components/feedback/LoadingState'

/** UX routing only. The backend remains authoritative for every resource and action. */
export function RoleProtectedRoute({ role, children }: PropsWithChildren<{ role: UserRole }>) {
  const { user, status, errorMessage, refresh } = useAuth()
  const location = useLocation()
  if (status === 'loading') return <LoadingState />
  if (status === 'error') return <ErrorState message={errorMessage ?? 'Your session could not be checked.'} onRetry={() => void refresh()} />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (!user.roles.includes(role)) return <Navigate to={getWorkspacePath(user.roles)} replace />
  return children
}

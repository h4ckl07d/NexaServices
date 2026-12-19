import { createBrowserRouter } from 'react-router'
import { AppLayout } from '../components/layout/AppLayout'
import { ForgotPasswordPage } from '../pages/auth/ForgotPasswordPage'
import { LoginPage } from '../pages/auth/LoginPage'
import { RegisterPage } from '../pages/auth/RegisterPage'
import { ResetPasswordPage } from '../pages/auth/ResetPasswordPage'
import { HomePage } from '../pages/HomePage'
import { NotFoundPage } from '../pages/NotFoundPage'
import { WorkspacePage } from '../pages/WorkspacePage'
import { RoleProtectedRoute } from './RoleProtectedRoute'
import type { UserRole } from '../types/auth'

function roleWorkspace(role: UserRole, path: string) {
  return {
    path,
    element: <RoleProtectedRoute role={role}><AppLayout role={role} /></RoleProtectedRoute>,
    children: [
      { index: true, element: <WorkspacePage role={role} /> },
      { path: '*', element: <WorkspacePage role={role} /> },
    ],
  }
}

export const router = createBrowserRouter([
  { path: '/', element: <HomePage /> },
  { path: '/login', element: <LoginPage /> },
  { path: '/register', element: <RegisterPage /> },
  { path: '/forgot-password', element: <ForgotPasswordPage /> },
  { path: '/reset-password', element: <ResetPasswordPage /> },
  roleWorkspace('CUSTOMER', '/customer'),
  roleWorkspace('SUPPORT_AGENT', '/support'),
  roleWorkspace('ADMIN', '/admin'),
  { path: '*', element: <NotFoundPage /> },
])

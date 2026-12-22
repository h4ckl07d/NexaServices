import { createBrowserRouter, Navigate } from 'react-router'
import { AppLayout } from '../components/layout/AppLayout'
import { ForgotPasswordPage } from '../pages/auth/ForgotPasswordPage'
import { LoginPage } from '../pages/auth/LoginPage'
import { RegisterPage } from '../pages/auth/RegisterPage'
import { ResetPasswordPage } from '../pages/auth/ResetPasswordPage'
import {
  CustomerDashboardPage, CustomerDocumentsPage, CustomerInvoiceDetailPage,
  CustomerInvoicesPage, CustomerProfilePage, CustomerSupportPage, CustomerTicketDetailPage,
} from '../pages/customer/CustomerPages'
import { HomePage } from '../pages/HomePage'
import { NotFoundPage } from '../pages/NotFoundPage'
import {
  AdminDashboardPage, AdminSettingsPage, AdminTicketDetailPage,
  AdminTicketsPage, AdminUserDetailPage, AdminUsersPage,
} from '../pages/admin/AdminPages'
import {
  SupportDashboardPage, SupportTicketDetailPage, SupportTicketsPage,
} from '../pages/support/SupportPages'
import { RoleProtectedRoute } from './RoleProtectedRoute'

export const router = createBrowserRouter([
  { path: '/', element: <HomePage /> },
  { path: '/login', element: <LoginPage /> },
  { path: '/register', element: <RegisterPage /> },
  { path: '/forgot-password', element: <ForgotPasswordPage /> },
  { path: '/reset-password', element: <ResetPasswordPage /> },
  {
    path: '/customer',
    element: <RoleProtectedRoute role="CUSTOMER"><AppLayout role="CUSTOMER" /></RoleProtectedRoute>,
    children: [
      { index: true, element: <CustomerDashboardPage /> },
      { path: 'dashboard', element: <CustomerDashboardPage /> },
      { path: 'profile', element: <CustomerProfilePage /> },
      { path: 'invoices', element: <CustomerInvoicesPage /> },
      { path: 'invoices/:id', element: <CustomerInvoiceDetailPage /> },
      { path: 'documents', element: <CustomerDocumentsPage /> },
      { path: 'support', element: <CustomerSupportPage /> },
      { path: 'support/:id', element: <CustomerTicketDetailPage /> },
    ],
  },
  {
    path: '/support',
    element: <RoleProtectedRoute role="SUPPORT_AGENT"><AppLayout role="SUPPORT_AGENT" /></RoleProtectedRoute>,
    children: [
      { index: true, element: <Navigate to="/support/dashboard" replace /> },
      { path: 'dashboard', element: <SupportDashboardPage /> },
      { path: 'tickets', element: <SupportTicketsPage /> },
      { path: 'tickets/:id', element: <SupportTicketDetailPage /> },
      { path: '*', element: <Navigate to="/support/dashboard" replace /> },
    ],
  },
  {
    path: '/admin',
    element: <RoleProtectedRoute role="ADMIN"><AppLayout role="ADMIN" /></RoleProtectedRoute>,
    children: [
      { index: true, element: <Navigate to="/admin/dashboard" replace /> },
      { path: 'dashboard', element: <AdminDashboardPage /> },
      { path: 'users', element: <AdminUsersPage /> },
      { path: 'users/:id', element: <AdminUserDetailPage /> },
      { path: 'tickets', element: <AdminTicketsPage /> },
      { path: 'tickets/:id', element: <AdminTicketDetailPage /> },
      { path: 'settings', element: <AdminSettingsPage /> },
      { path: '*', element: <Navigate to="/admin/dashboard" replace /> },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
])

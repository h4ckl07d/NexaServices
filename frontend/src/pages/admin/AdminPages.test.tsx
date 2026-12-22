import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { ReactElement } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../providers/AuthProvider'
import { NotificationProvider } from '../../providers/NotificationProvider'
import * as authService from '../../services/auth'
import * as adminService from '../../services/admin'
import type { UserProfile } from '../../types/auth'
import { AdminDashboardPage, AdminTicketDetailPage, AdminUserDetailPage, AdminUsersPage } from './AdminPages'

vi.mock('../../services/admin', () => ({
  getDashboard: vi.fn(),
  listUsers: vi.fn(), listAllUsers: vi.fn(), getUser: vi.fn(),
  updateUserStatus: vi.fn(), updateUserRoles: vi.fn(),
  listTickets: vi.fn(), getTicket: vi.fn(), updateTicket: vi.fn(), listAuditLogs: vi.fn(),
}))

vi.mock('../../services/auth', () => ({
  getCurrentUser: vi.fn(),
  login: vi.fn(), register: vi.fn(), logout: vi.fn(),
  requestPasswordReset: vi.fn(), confirmPasswordReset: vi.fn(),
}))

const adminUser: UserProfile = {
  id: '33333333-3333-4333-8333-333333333333',
  email: 'admin@example.test', firstName: 'Ada', lastName: 'Admin', phone: null, roles: ['ADMIN'],
}

const user = (id: string, firstName: string, email: string): adminService.AdminUser => ({
  id, email, firstName, lastName: 'User', phone: null, enabled: true, roles: ['CUSTOMER'],
  createdAt: '2026-01-01T10:00:00Z', updatedAt: '2026-01-02T10:00:00Z',
})

function page<T>(content: T[] = []): {
  content: T[]; page: number; size: number; totalElements: number; totalPages: number; first: boolean; last: boolean
} {
  return { content, page: 0, size: 10, totalElements: content.length, totalPages: 1, first: true, last: true }
}

function renderPage(ui: ReactElement, initial = '/', routePath = '*') {
  vi.mocked(authService.getCurrentUser).mockResolvedValue(adminUser)
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(<QueryClientProvider client={queryClient}><AuthProvider><NotificationProvider>
    <MemoryRouter initialEntries={[initial]}><Routes><Route path={routePath} element={ui} /></Routes></MemoryRouter>
  </NotificationProvider></AuthProvider></QueryClientProvider>)
}

beforeAll(() => {
  HTMLDialogElement.prototype.showModal ??= function () { this.open = true }
  HTMLDialogElement.prototype.close ??= function () { this.open = false }
})

describe('administration workspace', () => {
  beforeEach(() => vi.clearAllMocks())

  it('shows dashboard totals and recent activity from the API', async () => {
    vi.mocked(adminService.getDashboard).mockResolvedValue({
      totalUsers: 10, activeUsers: 9, inactiveUsers: 1, customers: 6, supportAgents: 2, administrators: 1,
      totalInvoices: 12, draftInvoices: 1, issuedInvoices: 2, paidInvoices: 8, overdueInvoices: 1,
      totalDocuments: 7, totalTickets: 5, openTickets: 2, inProgressTickets: 1, resolvedTickets: 1, closedTickets: 1,
    })
    vi.mocked(adminService.listAuditLogs).mockResolvedValue(page())

    renderPage(<AdminDashboardPage />)

    expect(await screen.findByRole('heading', { name: /administration dashboard/i })).toBeInTheDocument()
    const summary = screen.getByRole('region', { name: 'Administration summary' })
    expect(summary).toHaveTextContent('Total users')
    expect(summary).toHaveTextContent('Customers')
    expect(summary).toHaveTextContent('Support agents')
    expect(summary).toHaveTextContent('Invoices')
    expect(summary).toHaveTextContent('Support tickets')
    expect(screen.getByRole('heading', { name: 'Recent activity' })).toBeInTheDocument()
  })

  it('filters users by name or email', async () => {
    const browser = userEvent.setup()
    vi.mocked(adminService.listAllUsers).mockResolvedValue([
      user('1', 'Sam', 'sam@example.test'), user('2', 'Ada', 'ada@example.test'),
    ])
    renderPage(<AdminUsersPage />)

    expect(await screen.findByText('sam@example.test')).toBeInTheDocument()
    await browser.type(screen.getByLabelText(/search users/i), 'ada')

    expect(screen.queryByText('sam@example.test')).not.toBeInTheDocument()
    expect(screen.getByText('ada@example.test')).toBeInTheDocument()
  })

  it('requires confirmation before deactivating an account', async () => {
    const browser = userEvent.setup()
    vi.mocked(adminService.getUser).mockResolvedValue(user('1', 'Sam', 'sam@example.test'))
    vi.mocked(adminService.updateUserStatus).mockResolvedValue(user('1', 'Sam', 'sam@example.test'))
    renderPage(<AdminUserDetailPage />, '/admin/users/1', '/admin/users/:id')

    await browser.click(await screen.findByRole('button', { name: /deactivate account/i }))
    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getByText(/deactivate this account/i)).toBeInTheDocument()
    expect(adminService.updateUserStatus).not.toHaveBeenCalled()

    await browser.click(within(dialog).getByRole('button', { name: /deactivate account/i }))
    expect(adminService.updateUserStatus).toHaveBeenCalledWith('1', false)
  })

  it('only shows status transitions permitted for the current ticket state', async () => {
    vi.mocked(adminService.getTicket).mockResolvedValue({
      id: '1', subject: 'Resolved ticket', status: 'RESOLVED',
      customer: { id: 'c', firstName: 'Sam', lastName: 'Customer', email: 'sam@example.test' },
      assignedAgent: { id: 'a', firstName: 'Ada', lastName: 'Agent' }, messages: [],
      createdAt: '2026-01-01T10:00:00Z', updatedAt: '2026-01-02T10:00:00Z',
    })
    vi.mocked(adminService.listAllUsers).mockResolvedValue([])
    renderPage(<AdminTicketDetailPage />, '/admin/tickets/1', '/admin/tickets/:id')

    expect(await screen.findByRole('button', { name: /mark in progress/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /mark closed/i })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /mark resolved/i })).not.toBeInTheDocument()
  })
})

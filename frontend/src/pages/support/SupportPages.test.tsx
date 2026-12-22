import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { ReactElement } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../providers/AuthProvider'
import { NotificationProvider } from '../../providers/NotificationProvider'
import * as authService from '../../services/auth'
import * as agentService from '../../services/agent'
import type { UserProfile } from '../../types/auth'
import { SupportDashboardPage, SupportTicketDetailPage } from './SupportPages'

vi.mock('../../services/agent', () => ({
  listAssignedTickets: vi.fn(),
  getAssignedTicket: vi.fn(),
  postAgentMessage: vi.fn(),
  updateAgentStatus: vi.fn(),
}))

vi.mock('../../services/auth', () => ({
  getCurrentUser: vi.fn(),
  login: vi.fn(), register: vi.fn(), logout: vi.fn(),
  requestPasswordReset: vi.fn(), confirmPasswordReset: vi.fn(),
}))

const agentUser: UserProfile = {
  id: '22222222-2222-4222-8222-222222222222',
  email: 'agent@example.test', firstName: 'Ada', lastName: 'Agent', phone: null, roles: ['SUPPORT_AGENT'],
}

const customer = { id: '11111111-1111-4111-8111-111111111111', firstName: 'Sam', lastName: 'Customer', email: 'sam@example.test' }
const assignedAgent = { id: agentUser.id, firstName: 'Ada', lastName: 'Agent' }

function page<T>(content: T[] = []): agentService.Page<T> {
  return { content, page: 0, size: 10, totalElements: content.length, totalPages: 1, first: true, last: true }
}

function renderPage(ui: ReactElement, initial = '/', routePath = '*') {
  vi.mocked(authService.getCurrentUser).mockResolvedValue(agentUser)
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(<QueryClientProvider client={queryClient}><AuthProvider><NotificationProvider>
    <MemoryRouter initialEntries={[initial]}><Routes><Route path={routePath} element={ui} /></Routes></MemoryRouter>
  </NotificationProvider></AuthProvider></QueryClientProvider>)
}

const ticket = (id: string, status: agentService.TicketStatus): agentService.TicketSummary => ({
  id, subject: `Ticket ${id}`, status, customer, assignedAgent,
  createdAt: '2026-01-01T10:00:00Z', updatedAt: '2026-01-02T10:00:00Z',
})

describe('support workspace', () => {
  beforeEach(() => vi.clearAllMocks())

  it('shows assigned ticket totals from the API', async () => {
    vi.mocked(agentService.listAssignedTickets).mockResolvedValue(page([
      ticket('1', 'OPEN'), ticket('2', 'IN_PROGRESS'),
    ]))

    renderPage(<SupportDashboardPage />)

    expect(await screen.findByRole('heading', { name: /support dashboard/i })).toBeInTheDocument()
    const summary = screen.getByRole('region', { name: 'Assigned ticket summary' })
    expect(summary).toHaveTextContent('Assigned')
    expect(summary).toHaveTextContent('Open')
    expect(summary).toHaveTextContent('In progress')
    expect(agentService.listAssignedTickets).toHaveBeenCalledWith(0, 100)
  })

  it('shows permitted customer context and validates responses', async () => {
    const user = userEvent.setup()
    vi.mocked(agentService.getAssignedTicket).mockResolvedValue({
      ...ticket('1', 'OPEN'), messages: [],
    })
    renderPage(<SupportTicketDetailPage />, '/support/tickets/1', '/support/tickets/:id')

    expect(await screen.findByText(customer.email)).toBeInTheDocument()
    expect(screen.queryByText(/password/i)).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /send response/i }))

    expect(await screen.findByText('Enter a message')).toBeInTheDocument()
    expect(agentService.postAgentMessage).not.toHaveBeenCalled()
  })
})

import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { ReactElement } from 'react'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { NotificationProvider } from '../../providers/NotificationProvider'
import * as customer from '../../services/customer'
import { CustomerDashboardPage, CustomerProfilePage, CustomerSupportPage } from './CustomerPages'

vi.mock('../../services/customer', () => ({
  getProfile: vi.fn(),
  updateProfile: vi.fn(),
  getInvoices: vi.fn(),
  getAllInvoices: vi.fn(),
  getInvoice: vi.fn(),
  getDocuments: vi.fn(),
  uploadDocument: vi.fn(),
  deleteDocument: vi.fn(),
  getTickets: vi.fn(),
  getTicket: vi.fn(),
  createTicket: vi.fn(),
  postTicketMessage: vi.fn(),
  downloadDocument: vi.fn(),
  downloadInvoice: vi.fn(),
}))

const profile: customer.CustomerProfile = {
  id: '11111111-1111-4111-8111-111111111111',
  email: 'sam@example.test',
  firstName: 'Sam',
  lastName: 'Customer',
  phone: null,
  roles: ['CUSTOMER'],
}

const invoices: customer.Invoice[] = [
  { id: '1', reference: 'INV-1', description: 'Design work', amount: 100, status: 'PAID', issuedAt: '2026-01-01', dueAt: '2026-01-31', createdAt: '2026-01-01' },
  { id: '2', reference: 'INV-2', description: 'Hosting', amount: 150, status: 'ISSUED', issuedAt: '2026-02-01', dueAt: '2026-02-28', createdAt: '2026-02-01' },
  { id: '3', reference: 'INV-3', description: 'Support', amount: 75, status: 'OVERDUE', issuedAt: '2026-03-01', dueAt: '2026-03-15', createdAt: '2026-03-01' },
]

function emptyPage<T>(): customer.Page<T> {
  return { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true }
}

function renderPage(ui: ReactElement) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={queryClient}>
      <NotificationProvider>
        <MemoryRouter>{ui}</MemoryRouter>
      </NotificationProvider>
    </QueryClientProvider>,
  )
}

describe('customer workspace', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(customer.getProfile).mockResolvedValue(profile)
  })

  it('shows welcome, invoice totals and recent activity from the API', async () => {
    vi.mocked(customer.getAllInvoices).mockResolvedValue(invoices)
    vi.mocked(customer.getInvoices).mockResolvedValue({ ...emptyPage<customer.Invoice>(), content: invoices.slice(0, 2), totalElements: 2, totalPages: 1 })
    vi.mocked(customer.getDocuments).mockResolvedValue(emptyPage())
    vi.mocked(customer.getTickets).mockResolvedValue(emptyPage())

    renderPage(<CustomerDashboardPage />)

    expect(await screen.findByRole('heading', { name: /welcome back, sam/i })).toBeInTheDocument()
    const summary = screen.getByRole('region', { name: 'Account summary' })
    const total = new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(325)
    expect(summary).toHaveTextContent(total)
    expect(summary).toHaveTextContent('Paid invoices')
    expect(summary).toHaveTextContent('Pending invoices')
    expect(screen.getByRole('heading', { name: 'Recent invoices' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Recent documents' })).toBeInTheDocument()
    expect(customer.getAllInvoices).toHaveBeenCalledOnce()
  })

  it('shows profile validation errors without submitting invalid data', async () => {
    const user = userEvent.setup()
    vi.mocked(customer.updateProfile).mockResolvedValue(profile)
    renderPage(<CustomerProfilePage />)

    const firstName = await screen.findByLabelText(/first name/i)
    await user.clear(firstName)
    await user.type(firstName, '   ')
    await user.click(screen.getByRole('button', { name: /save changes/i }))

    expect(await screen.findByText('Enter your first name')).toBeInTheDocument()
    expect(customer.updateProfile).not.toHaveBeenCalled()
  })

  it('shows an empty ticket list and validates new ticket subjects', async () => {
    const user = userEvent.setup()
    vi.mocked(customer.getTickets).mockResolvedValue(emptyPage())
    vi.mocked(customer.createTicket).mockResolvedValue({} as customer.TicketSummary)
    renderPage(<CustomerSupportPage />)

    expect(await screen.findByText('No support tickets')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /create ticket/i }))

    expect(await screen.findByText('Enter a subject')).toBeInTheDocument()
    expect(customer.createTicket).not.toHaveBeenCalled()
  })
})

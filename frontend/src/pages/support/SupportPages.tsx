import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useParams } from 'react-router'
import { z } from 'zod'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { EmptyState } from '../../components/feedback/EmptyState'
import { ErrorState } from '../../components/feedback/ErrorState'
import { LoadingState } from '../../components/feedback/LoadingState'
import { DataTable, type Column } from '../../components/tables/DataTable'
import { getApiErrorMessage, useApiErrorHandler } from '../../providers/auth-context'
import { useNotifications } from '../../providers/notification-context'
import * as agent from '../../services/agent'
import type { TicketStatus } from '../../services/agent'

const pageSize = 10
const date = (value: string) => new Date(value).toLocaleString()
const statusLabel = (status: TicketStatus) => status.replace('_', ' ')

const agentTransitions: Record<TicketStatus, TicketStatus[]> = {
  OPEN: ['IN_PROGRESS'],
  IN_PROGRESS: ['RESOLVED'],
  RESOLVED: ['IN_PROGRESS'],
  CLOSED: [],
}

function Heading({ title, description, action }: { title: string; description: string; action?: React.ReactNode }) {
  return <header className="workspace-heading"><div><span className="eyebrow">Support workspace</span><h1>{title}</h1><p>{description}</p></div>{action}</header>
}

function QueryError({ error, retry }: { error: unknown; retry: () => void }) {
  return <ErrorState message={getApiErrorMessage(error)} onRetry={retry} />
}

function Status({ value }: { value: TicketStatus }) {
  return <span className={`status-pill status-pill--${value.toLowerCase()}`}>{statusLabel(value)}</span>
}

function Pagination({ page, totalPages, onPage }: { page: number; totalPages: number; onPage: (next: number) => void }) {
  if (totalPages <= 1) return null
  return <nav className="pagination" aria-label="Pagination">
    <Button variant="secondary" disabled={page === 0} onClick={() => onPage(page - 1)}>Previous</Button>
    <span>Page {page + 1} of {totalPages}</span>
    <Button variant="secondary" disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>Next</Button>
  </nav>
}

function ticketColumns(): Column<agent.TicketSummary>[] {
  return [
    { key: 'subject', header: 'Ticket', render: (row) => <Link className="table-link" to={`/support/tickets/${row.id}`}>{row.subject}</Link> },
    { key: 'customer', header: 'Customer', render: (row) => `${row.customer.firstName} ${row.customer.lastName}` },
    { key: 'status', header: 'Status', render: (row) => <Status value={row.status} /> },
    { key: 'updated', header: 'Last updated', render: (row) => date(row.updatedAt) },
  ]
}

export function SupportDashboardPage() {
  const query = useQuery({ queryKey: ['support', 'assigned', 'summary'], queryFn: () => agent.listAssignedTickets(0, 100) })

  if (query.isLoading) return <LoadingState label="Loading your support dashboard…" />
  if (query.error) return <QueryError error={query.error} retry={() => { void query.refetch() }} />

  const tickets = query.data?.content ?? []
  const count = (status: TicketStatus) => tickets.filter((ticket) => ticket.status === status).length

  return <div className="workspace-page">
    <Heading title="Support dashboard" description="Tickets currently assigned to you." action={<Link className="button button--secondary" to="/support/tickets">Open ticket queue</Link>} />
    <section className="role-metrics" aria-label="Assigned ticket summary">
      <article><span>Assigned</span><strong>{tickets.length}</strong><small>Your queue</small></article>
      <article><span>Open</span><strong>{count('OPEN')}</strong><small>Awaiting triage</small></article>
      <article><span>In progress</span><strong>{count('IN_PROGRESS')}</strong><small>Being handled</small></article>
      <article><span>Resolved</span><strong>{count('RESOLVED')}</strong><small>Awaiting closure by admin</small></article>
    </section>
    <section className="role-panel">
      <div className="customer-panel__heading"><div><h2>Recent assigned tickets</h2><p>Newest activity first</p></div><Link to="/support/tickets">All tickets</Link></div>
      <DataTable rows={tickets.slice(0, 5)} columns={ticketColumns()} getRowKey={(row) => row.id} emptyTitle="No assigned tickets" emptyDescription="Tickets assigned to you will appear here." />
    </section>
  </div>
}

export function SupportTicketsPage() {
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['support', 'assigned', page], queryFn: () => agent.listAssignedTickets(page, pageSize) })

  return <div className="workspace-page">
    <Heading title="Assigned tickets" description="Review and respond to tickets assigned to you." />
    {query.isLoading ? <LoadingState label="Loading assigned tickets…" /> : query.error ? <QueryError error={query.error} retry={() => { void query.refetch() }} /> : <>
      <div className="role-panel"><DataTable rows={query.data?.content ?? []} columns={ticketColumns()} getRowKey={(row) => row.id} emptyTitle="No assigned tickets" emptyDescription="There are no tickets assigned to you right now." /></div>
      <Pagination page={page} totalPages={query.data?.totalPages ?? 0} onPage={setPage} />
    </>}
  </div>
}

const messageSchema = z.object({ body: z.string().trim().min(1, 'Enter a message').max(5000, 'Message must be 5000 characters or fewer') })
type MessageForm = z.infer<typeof messageSchema>

export function SupportTicketDetailPage() {
  const { id = '' } = useParams()
  const client = useQueryClient()
  const notify = useNotifications().notify
  const handleError = useApiErrorHandler()
  const query = useQuery({ queryKey: ['support', 'ticket', id], queryFn: () => agent.getAssignedTicket(id), enabled: Boolean(id) })
  const form = useForm<MessageForm>({ resolver: zodResolver(messageSchema) })

  const message = useMutation({
    mutationFn: (body: string) => agent.postAgentMessage(id, body),
    onSuccess: (created) => {
      form.reset()
      notify('Response sent', 'success')
      client.setQueryData<agent.TicketDetail>(['support', 'ticket', id], (current) => current ? { ...current, messages: [...current.messages, created] } : current)
      void client.invalidateQueries({ queryKey: ['support', 'assigned'] })
    },
    onError: handleError,
  })

  const status = useMutation({
    mutationFn: (next: TicketStatus) => agent.updateAgentStatus(id, next),
    onSuccess: (updated) => {
      notify(`Ticket marked ${statusLabel(updated.status)}`, 'success')
      client.setQueryData(['support', 'ticket', id], updated)
      void client.invalidateQueries({ queryKey: ['support', 'assigned'] })
    },
    onError: handleError,
  })

  if (query.isLoading) return <LoadingState label="Loading ticket…" />
  if (query.error || !query.data) return <QueryError error={query.error} retry={() => { void query.refetch() }} />

  const ticket = query.data
  const allowed = agentTransitions[ticket.status]

  return <div className="workspace-page">
    <Heading title={ticket.subject} description={`Opened ${date(ticket.createdAt)}`} action={<Status value={ticket.status} />} />
    <section className="role-panel"><div className="context-card">
      <div><span>Customer</span><strong>{ticket.customer.firstName} {ticket.customer.lastName}</strong></div>
      <div><span>Email</span><strong>{ticket.customer.email}</strong></div>
      <div><span>Assigned agent</span><strong>{ticket.assignedAgent ? `${ticket.assignedAgent.firstName} ${ticket.assignedAgent.lastName}` : 'Unassigned'}</strong></div>
      <div><span>Last updated</span><strong>{date(ticket.updatedAt)}</strong></div>
    </div></section>
    <section className="role-panel">
      <h2>Conversation</h2>
      {ticket.messages.length ? <div className="thread">{ticket.messages.map((item) => <article className="message" key={item.id}>
        <header><strong>{item.authorName}</strong><time>{date(item.createdAt)}</time></header><p>{item.body}</p>
      </article>)}</div> : <EmptyState title="No messages yet" description="Send the first response to this ticket." />}
    </section>
    {ticket.status === 'CLOSED' ? <p className="notice-panel">This ticket is closed and can no longer receive responses.</p> : <form className="role-panel" onSubmit={form.handleSubmit((value) => message.mutate(value.body))}>
      <TextField label="Your response" placeholder="Write a response to the customer…" error={form.formState.errors.body?.message} {...form.register('body')} />
      <div className="form-actions"><Button type="submit" loading={message.isPending}>Send response</Button></div>
    </form>}
    {allowed.length > 0 && <section className="role-panel"><div className="customer-panel__heading"><div><h2>Update status</h2><p>Only transitions permitted by the backend are shown.</p></div></div><div className="role-actions">
      {allowed.map((next) => <Button key={next} variant="secondary" loading={status.isPending && status.variables === next} onClick={() => status.mutate(next)}>Mark {statusLabel(next)}</Button>)}
    </div></section>}
    <Link to="/support/tickets" className="back-link">← Back to assigned tickets</Link>
  </div>
}

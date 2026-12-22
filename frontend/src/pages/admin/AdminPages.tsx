import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useParams } from 'react-router'
import { z } from 'zod'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { ConfirmDialog } from '../../components/feedback/ConfirmDialog'
import { EmptyState } from '../../components/feedback/EmptyState'
import { ErrorState } from '../../components/feedback/ErrorState'
import { LoadingState } from '../../components/feedback/LoadingState'
import { DataTable, type Column } from '../../components/tables/DataTable'
import { getApiErrorMessage, useApiErrorHandler } from '../../providers/auth-context'
import { useNotifications } from '../../providers/notification-context'
import * as admin from '../../services/admin'
import type { TicketStatus } from '../../services/agent'
import type { UserRole } from '../../types/auth'

const pageSize = 10
const allRoles: UserRole[] = ['CUSTOMER', 'SUPPORT_AGENT', 'ADMIN']
const roleLabel: Record<UserRole, string> = { CUSTOMER: 'Customer', SUPPORT_AGENT: 'Support agent', ADMIN: 'Administrator' }
const date = (value: string) => new Date(value).toLocaleString()
const statusLabel = (status: TicketStatus) => status.replace('_', ' ')

const adminTransitions: Record<TicketStatus, TicketStatus[]> = {
  OPEN: ['IN_PROGRESS'],
  IN_PROGRESS: ['RESOLVED'],
  RESOLVED: ['IN_PROGRESS', 'CLOSED'],
  CLOSED: [],
}

function Heading({ title, description, action }: { title: string; description: string; action?: React.ReactNode }) {
  return <header className="workspace-heading"><div><span className="eyebrow">Administration</span><h1>{title}</h1><p>{description}</p></div>{action}</header>
}

function QueryError({ error, retry }: { error: unknown; retry: () => void }) {
  return <ErrorState message={getApiErrorMessage(error)} onRetry={retry} />
}

function Status({ value }: { value: string }) {
  const status = value.toLowerCase()
  const tone = value === 'IN_PROGRESS' ? 'in_progress' : status
  return <span className={`status-pill status-pill--${tone}`}>{statusLabel(value as TicketStatus)}</span>
}

function Pagination({ page, totalPages, onPage }: { page: number; totalPages: number; onPage: (next: number) => void }) {
  if (totalPages <= 1) return null
  return <nav className="pagination" aria-label="Pagination">
    <Button variant="secondary" disabled={page === 0} onClick={() => onPage(page - 1)}>Previous</Button>
    <span>Page {page + 1} of {totalPages}</span>
    <Button variant="secondary" disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>Next</Button>
  </nav>
}

function userColumns(): Column<admin.AdminUser>[] {
  return [
    { key: 'name', header: 'User', render: (row) => <Link className="table-link" to={`/admin/users/${row.id}`}>{row.firstName} {row.lastName}</Link> },
    { key: 'email', header: 'Email', render: (row) => row.email },
    { key: 'roles', header: 'Roles', render: (row) => row.roles.map((role) => roleLabel[role] ?? role).join(', ') },
    { key: 'status', header: 'Status', render: (row) => <Status value={row.enabled ? 'ACTIVE' : 'INACTIVE'} /> },
    { key: 'updated', header: 'Updated', render: (row) => date(row.updatedAt) },
  ]
}

function ticketColumns(): Column<admin.TicketSummary>[] {
  return [
    { key: 'subject', header: 'Ticket', render: (row) => <Link className="table-link" to={`/admin/tickets/${row.id}`}>{row.subject}</Link> },
    { key: 'customer', header: 'Customer', render: (row) => `${row.customer.firstName} ${row.customer.lastName}` },
    { key: 'agent', header: 'Assigned agent', render: (row) => row.assignedAgent ? `${row.assignedAgent.firstName} ${row.assignedAgent.lastName}` : 'Unassigned' },
    { key: 'status', header: 'Status', render: (row) => <Status value={row.status} /> },
    { key: 'updated', header: 'Last updated', render: (row) => date(row.updatedAt) },
  ]
}

export function AdminDashboardPage() {
  const dashboard = useQuery({ queryKey: ['admin', 'dashboard'], queryFn: admin.getDashboard })
  const activity = useQuery({ queryKey: ['admin', 'audit', 'recent'], queryFn: () => admin.listAuditLogs(0, 5) })

  if (dashboard.isLoading || activity.isLoading) return <LoadingState label="Loading administration dashboard…" />
  if (dashboard.error) return <QueryError error={dashboard.error} retry={() => { void dashboard.refetch() }} />
  if (activity.error) return <QueryError error={activity.error} retry={() => { void activity.refetch() }} />

  const data = dashboard.data
  if (!data) return <ErrorState message="Dashboard data is unavailable." onRetry={() => { void dashboard.refetch() }} />

  const logs = activity.data?.content ?? []
  const columns: Column<admin.AuditLog>[] = [
    { key: 'event', header: 'Event', render: (row) => row.eventType.replace(/_/g, ' ') },
    { key: 'description', header: 'Description', render: (row) => row.description },
    { key: 'actor', header: 'Actor', render: (row) => row.actorId },
    { key: 'when', header: 'When', render: (row) => date(row.createdAt) },
  ]

  return <div className="workspace-page">
    <Heading title="Administration dashboard" description="A summary of accounts, billing and support activity." action={<Link className="button button--secondary" to="/admin/users">Manage users</Link>} />
    <section className="role-metrics" aria-label="Administration summary">
      <article><span>Total users</span><strong>{data.totalUsers}</strong><small>{data.activeUsers} active · {data.inactiveUsers} inactive</small></article>
      <article><span>Customers</span><strong>{data.customers}</strong><small>Customer accounts</small></article>
      <article><span>Support agents</span><strong>{data.supportAgents}</strong><small>Agent accounts</small></article>
      <article><span>Invoices</span><strong>{data.totalInvoices}</strong><small>{data.paidInvoices} paid · {data.overdueInvoices} overdue</small></article>
      <article><span>Support tickets</span><strong>{data.totalTickets}</strong><small>{data.openTickets} open · {data.inProgressTickets} in progress</small></article>
    </section>
    <section className="role-panel">
      <div className="customer-panel__heading"><div><h2>Recent activity</h2><p>Latest audited events</p></div></div>
      <DataTable rows={logs} columns={columns} getRowKey={(row) => row.id} emptyTitle="No activity yet" emptyDescription="Audited actions will appear here." />
    </section>
  </div>
}

export function AdminUsersPage() {
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['admin', 'users', 'all'], queryFn: admin.listAllUsers })

  if (query.isLoading) return <LoadingState label="Loading users…" />
  if (query.error) return <QueryError error={query.error} retry={() => { void query.refetch() }} />

  const term = search.trim().toLowerCase()
  const filtered = (query.data ?? []).filter((user) => !term
    || `${user.firstName} ${user.lastName} ${user.email}`.toLowerCase().includes(term))
  const paged = filtered.slice(page * pageSize, (page + 1) * pageSize)

  return <div className="workspace-page">
    <Heading title="Users" description="Search accounts and manage access." />
    <div className="role-toolbar"><TextField label="Search users" placeholder="Name or email" value={search} onChange={(event) => { setSearch(event.target.value); setPage(0) }} /></div>
    <div className="role-panel"><DataTable rows={paged} columns={userColumns()} getRowKey={(row) => row.id} emptyTitle="No matching users" emptyDescription="Try a different name or email." /></div>
    <Pagination page={page} totalPages={Math.ceil(filtered.length / pageSize)} onPage={setPage} />
  </div>
}

const roleSchema = z.object({ roles: z.array(z.enum(['CUSTOMER', 'SUPPORT_AGENT', 'ADMIN'])).min(1, 'Select at least one role') })
type RoleForm = z.infer<typeof roleSchema>

export function AdminUserDetailPage() {
  const { id = '' } = useParams()
  const client = useQueryClient()
  const notify = useNotifications().notify
  const handleError = useApiErrorHandler()
  const [statusConfirm, setStatusConfirm] = useState<boolean | null>(null)
  const [roleConfirm, setRoleConfirm] = useState<UserRole[] | null>(null)
  const query = useQuery({ queryKey: ['admin', 'user', id], queryFn: () => admin.getUser(id), enabled: Boolean(id) })
  const form = useForm<RoleForm>({ resolver: zodResolver(roleSchema), values: query.data ? { roles: query.data.roles } : undefined })

  const statusMutation = useMutation({
    mutationFn: (enabled: boolean) => admin.updateUserStatus(id, enabled),
    onSuccess: (user) => {
      notify(user.enabled ? 'Account activated' : 'Account deactivated', 'success')
      setStatusConfirm(null)
      client.setQueryData(['admin', 'user', id], user)
      void client.invalidateQueries({ queryKey: ['admin', 'users'] })
      void client.invalidateQueries({ queryKey: ['admin', 'dashboard'] })
    },
    onError: handleError,
  })

  const rolesMutation = useMutation({
    mutationFn: (roles: UserRole[]) => admin.updateUserRoles(id, roles),
    onSuccess: (user) => {
      notify('User roles updated', 'success')
      setRoleConfirm(null)
      client.setQueryData(['admin', 'user', id], user)
      void client.invalidateQueries({ queryKey: ['admin', 'users'] })
    },
    onError: handleError,
  })

  if (query.isLoading) return <LoadingState label="Loading user…" />
  if (query.error || !query.data) return <QueryError error={query.error} retry={() => { void query.refetch() }} />

  const user = query.data
  return <div className="workspace-page">
    <Heading title={`${user.firstName} ${user.lastName}`} description={user.email} action={<Link className="button button--secondary" to="/admin/users">Back to users</Link>} />
    <section className="role-panel"><div className="context-card">
      <div><span>Account status</span><strong>{user.enabled ? 'Active' : 'Inactive'}</strong></div>
      <div><span>Phone</span><strong>{user.phone ?? 'Not provided'}</strong></div>
      <div><span>Created</span><strong>{date(user.createdAt)}</strong></div>
      <div><span>Last updated</span><strong>{date(user.updatedAt)}</strong></div>
    </div></section>
    <section className="role-panel">
      <div className="customer-panel__heading"><div><h2>Account access</h2><p>Activate or deactivate this account.</p></div></div>
      <Button variant={user.enabled ? 'danger' : 'primary'} loading={statusMutation.isPending} onClick={() => setStatusConfirm(!user.enabled)}>
        {user.enabled ? 'Deactivate account' : 'Activate account'}
      </Button>
    </section>
    <form className="role-panel" onSubmit={form.handleSubmit((value) => setRoleConfirm(value.roles))}>
      <div className="customer-panel__heading"><div><h2>Roles</h2><p>Changes are applied after confirmation.</p></div></div>
      <div className="role-actions">{allRoles.map((role) => <label key={role} className="role-check"><input type="checkbox" value={role} {...form.register('roles')} /> {roleLabel[role]}</label>)}</div>
      {form.formState.errors.roles && <span className="field-error">{form.formState.errors.roles.message}</span>}
      <div className="form-actions"><Button type="submit" variant="secondary">Review role changes</Button></div>
    </form>
    <ConfirmDialog open={statusConfirm !== null} title={statusConfirm ? 'Activate this account?' : 'Deactivate this account?'}
      description={statusConfirm ? 'The user will be able to sign in again.' : 'The user will no longer be able to sign in.'}
      confirmLabel={statusConfirm ? 'Activate account' : 'Deactivate account'} busy={statusMutation.isPending}
      onCancel={() => setStatusConfirm(null)} onConfirm={() => statusConfirm !== null && statusMutation.mutate(statusConfirm)} />
    <ConfirmDialog open={roleConfirm !== null} title="Change user roles?" description={`New roles: ${(roleConfirm ?? []).map((role) => roleLabel[role]).join(', ')}.`}
      confirmLabel="Save roles" busy={rolesMutation.isPending} onCancel={() => setRoleConfirm(null)}
      onConfirm={() => roleConfirm && rolesMutation.mutate(roleConfirm)} />
  </div>
}

export function AdminTicketsPage() {
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['admin', 'tickets', page], queryFn: () => admin.listTickets(page, pageSize) })

  return <div className="workspace-page">
    <Heading title="Support tickets" description="View all tickets across every customer." />
    {query.isLoading ? <LoadingState label="Loading tickets…" /> : query.error ? <QueryError error={query.error} retry={() => { void query.refetch() }} /> : <>
      <div className="role-panel"><DataTable rows={query.data?.content ?? []} columns={ticketColumns()} getRowKey={(row) => row.id} emptyTitle="No tickets" emptyDescription="Support tickets will appear here." /></div>
      <Pagination page={page} totalPages={query.data?.totalPages ?? 0} onPage={setPage} />
    </>}
  </div>
}

const assignSchema = z.object({ agentId: z.string().uuid('Choose a support agent') })
type AssignForm = z.infer<typeof assignSchema>

export function AdminTicketDetailPage() {
  const { id = '' } = useParams()
  const client = useQueryClient()
  const notify = useNotifications().notify
  const handleError = useApiErrorHandler()
  const query = useQuery({ queryKey: ['admin', 'ticket', id], queryFn: () => admin.getTicket(id), enabled: Boolean(id) })
  const agents = useQuery({ queryKey: ['admin', 'users', 'agents'], queryFn: async () => (await admin.listAllUsers()).filter((user) => user.roles.includes('SUPPORT_AGENT')) })
  const form = useForm<AssignForm>({ resolver: zodResolver(assignSchema), values: query.data?.assignedAgent ? { agentId: query.data.assignedAgent.id } : undefined })

  const update = useMutation({
    mutationFn: (changes: admin.AdminTicketUpdate) => admin.updateTicket(id, changes),
    onSuccess: (ticket) => {
      notify('Ticket updated', 'success')
      client.setQueryData(['admin', 'ticket', id], ticket)
      void client.invalidateQueries({ queryKey: ['admin', 'tickets'] })
    },
    onError: handleError,
  })

  if (query.isLoading || agents.isLoading) return <LoadingState label="Loading ticket…" />
  if (query.error || !query.data) return <QueryError error={query.error} retry={() => { void query.refetch() }} />
  if (agents.error) return <QueryError error={agents.error} retry={() => { void agents.refetch() }} />

  const ticket = query.data
  const allowed = adminTransitions[ticket.status]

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
      </article>)}</div> : <EmptyState title="No messages yet" description="This ticket has no messages." />}
    </section>
    <form className="role-panel" onSubmit={form.handleSubmit((value) => update.mutate({ agentId: value.agentId }))}>
      <div className="customer-panel__heading"><div><h2>Assign support agent</h2><p>Only accounts with the support-agent role can be selected.</p></div></div>
      <label className="field"><span>Support agent</span><select {...form.register('agentId')}>
        <option value="">Choose an agent</option>
        {(agents.data ?? []).map((user) => <option key={user.id} value={user.id}>{user.firstName} {user.lastName}</option>)}
      </select></label>
      {form.formState.errors.agentId && <span className="field-error">{form.formState.errors.agentId.message}</span>}
      <div className="form-actions"><Button type="submit" loading={update.isPending}>Assign agent</Button></div>
    </form>
    {allowed.length > 0 && <section className="role-panel"><div className="customer-panel__heading"><div><h2>Update status</h2><p>Only transitions permitted by the backend are shown.</p></div></div><div className="role-actions">
      {allowed.map((next) => <Button key={next} variant="secondary" loading={update.isPending && update.variables?.status === next} onClick={() => update.mutate({ status: next })}>Mark {statusLabel(next)}</Button>)}
    </div></section>}
    <Link to="/admin/tickets" className="back-link">← Back to all tickets</Link>
  </div>
}

export function AdminSettingsPage() {
  return <div className="workspace-page">
    <Heading title="Settings" description="Deployment-managed configuration." />
    <section className="role-panel">
      <h2>No editable settings in this workspace</h2>
      <p className="form-note">Security mode, database, email, document storage and operational limits are fixed at deployment. They are intentionally not exposed or editable in the student interface.</p>
    </section>
  </div>
}

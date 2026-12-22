import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate, useParams } from 'react-router'
import { z } from 'zod'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { ConfirmDialog } from '../../components/feedback/ConfirmDialog'
import { EmptyState } from '../../components/feedback/EmptyState'
import { ErrorState } from '../../components/feedback/ErrorState'
import { LoadingState } from '../../components/feedback/LoadingState'
import { DataTable, type Column } from '../../components/tables/DataTable'
import { useNotifications } from '../../providers/notification-context'
import { getApiErrorMessage } from '../../providers/auth-context'
import * as customer from '../../services/customer'

const pageSize = 10
const money = (amount: number) => new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(amount)
const date = (value?: string | null) => value ? new Date(value).toLocaleDateString() : '—'
const qk = { profile: ['customer', 'profile'], invoices: ['customer', 'invoices'], documents: ['customer', 'documents'], tickets: ['customer', 'tickets'] }
function Heading({ title, description, action }: { title: string; description: string; action?: React.ReactNode }) {
  return <header className="workspace-heading"><div><span className="eyebrow">Customer workspace</span><h1>{title}</h1><p>{description}</p></div>{action}</header>
}
function QueryError({ error, retry }: { error: unknown; retry: () => void }) { return <ErrorState message={getApiErrorMessage(error)} onRetry={retry} /> }
function Status({ value }: { value: string }) { return <span className={`status-pill status-pill--${value.toLowerCase()}`}>{value.replace('_', ' ')}</span> }

export function CustomerDashboardPage() {
  const profile = useQuery({ queryKey: qk.profile, queryFn: customer.getProfile })
  const summary = useQuery({ queryKey: [...qk.invoices, 'summary'], queryFn: customer.getAllInvoices })
  const invoices = useQuery({ queryKey: [...qk.invoices, 'recent'], queryFn: () => customer.getInvoices({ size: 5 }) })
  const docs = useQuery({ queryKey: [...qk.documents, 'recent'], queryFn: () => customer.getDocuments(0, 5) })
  const tickets = useQuery({ queryKey: [...qk.tickets, 'count'], queryFn: () => customer.getTickets(0, 100) })
  const loading = profile.isLoading || summary.isLoading || invoices.isLoading || docs.isLoading || tickets.isLoading
  const error = profile.error ?? summary.error ?? invoices.error ?? docs.error ?? tickets.error
  const retry = () => { void Promise.all([profile.refetch(), summary.refetch(), invoices.refetch(), docs.refetch(), tickets.refetch()]) }
  if (loading) return <LoadingState label="Loading your dashboard…" />
  if (error) return <QueryError error={error} retry={retry} />
  const allInvoices = summary.data ?? []
  const recentInvoices = invoices.data?.content ?? []
  const recentDocs = docs.data?.content ?? []
  const rows = tickets.data?.content ?? []
  const invoiceAmount = allInvoices.reduce((sum, item) => sum + item.amount, 0)
  const paidCount = allInvoices.filter((item) => item.status === 'PAID').length
  const pendingCount = allInvoices.filter((item) => item.status === 'ISSUED' || item.status === 'DRAFT' || item.status === 'OVERDUE').length
  const open = rows.filter((ticket) => ticket.status === 'OPEN' || ticket.status === 'IN_PROGRESS').length
  const invoiceColumns: Column<customer.Invoice>[] = [
    { key: 'reference', header: 'Invoice', render: (row) => <Link to={`/customer/invoices/${row.id}`} className="table-link">{row.reference}</Link> },
    { key: 'date', header: 'Issued', render: (row) => date(row.issuedAt) },
    { key: 'amount', header: 'Amount', align: 'right', render: (row) => money(row.amount) },
    { key: 'status', header: 'Status', render: (row) => <Status value={row.status} /> },
  ]
  return <div className="customer-page"><Heading title={`Welcome back${profile.data?.firstName ? `, ${profile.data.firstName}` : ''}`} description="Here’s an overview of your services and recent activity." action={<Link className="button button--secondary" to="/customer/profile">View profile</Link>} />
    <section className="customer-stats" aria-label="Account summary"><article><span>Total invoiced</span><strong>{money(invoiceAmount)}</strong><small>Across {allInvoices.length} invoices</small></article><article><span>Paid invoices</span><strong>{paidCount}</strong><small>Paid in full</small></article><article><span>Pending invoices</span><strong>{pendingCount}</strong><small>Draft, issued or overdue</small></article><article><span>Open support tickets</span><strong>{tickets.data?.totalElements ? `${open}${tickets.data.totalElements > rows.length ? '+' : ''}` : open}</strong><small>Open or in progress</small></article></section>
    <section className="customer-panel"><div className="customer-panel__heading"><div><h2>Recent invoices</h2><p>Your latest billing activity</p></div><Link to="/customer/invoices">All invoices</Link></div><DataTable rows={recentInvoices} columns={invoiceColumns} getRowKey={(row) => row.id} emptyTitle="No invoices yet" emptyDescription="Your invoices will appear here when they are issued." /></section>
    <section className="customer-panel"><div className="customer-panel__heading"><div><h2>Recent documents</h2><p>Files in your secure document library</p></div><Link to="/customer/documents">All documents</Link></div>{recentDocs.length ? <ul className="recent-docs">{recentDocs.map((doc) => <li key={doc.id}><span className="document-icon">FILE</span><span><strong>{doc.displayName}</strong><small>{doc.mimeType} · {formatBytes(doc.fileSize)}</small></span><small>{date(doc.createdAt)}</small></li>)}</ul> : <EmptyState title="No documents yet" description="Uploaded documents will appear here." />}</section>
  </div>
}

const profileSchema = z.object({ firstName: z.string().trim().min(1, 'Enter your first name').max(100), lastName: z.string().trim().min(1, 'Enter your last name').max(100), phone: z.string().max(50, 'Phone number is too long') })
type ProfileForm = z.infer<typeof profileSchema>
export function CustomerProfilePage() {
  const notify = useNotifications().notify
  const client = useQueryClient()
  const query = useQuery({ queryKey: qk.profile, queryFn: customer.getProfile })
  const form = useForm<ProfileForm>({ resolver: zodResolver(profileSchema), values: query.data ? { firstName: query.data.firstName, lastName: query.data.lastName, phone: query.data.phone ?? '' } : undefined })
  const mutation = useMutation({ mutationFn: customer.updateProfile, onSuccess: (data) => { client.setQueryData(qk.profile, data); notify('Profile updated', 'success') }, onError: (error) => notify(getApiErrorMessage(error), 'error') })
  if (query.isLoading) return <LoadingState label="Loading your profile…" />
  if (query.error || !query.data) return <QueryError error={query.error} retry={() => { void query.refetch() }} />
  return <div className="customer-page"><Heading title="Your profile" description="Review and update the contact details on your account." /><form className="customer-form customer-panel" onSubmit={form.handleSubmit((value) => mutation.mutate({ ...value, phone: value.phone || null } as never))}>
    <div className="profile-identity"><div className="profile-avatar">{query.data.firstName[0]}{query.data.lastName[0]}</div><div><strong>{query.data.firstName} {query.data.lastName}</strong><span>{query.data.email}</span></div></div>
    <div className="form-grid"><TextField label="First name" error={form.formState.errors.firstName?.message} {...form.register('firstName')} /><TextField label="Last name" error={form.formState.errors.lastName?.message} {...form.register('lastName')} /><TextField label="Email address" value={query.data.email} disabled /><TextField label="Phone number" error={form.formState.errors.phone?.message} {...form.register('phone')} /></div>
    <p className="form-note">Email address and account role are managed securely and can’t be changed here.</p><div className="form-actions"><Button type="submit" loading={mutation.isPending}>Save changes</Button></div>
  </form></div>
}

export function CustomerInvoicesPage() {
  const [search, setSearch] = useState(''); const [term, setTerm] = useState(''); const [status, setStatus] = useState(''); const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: [...qk.invoices, { term, status, page }], queryFn: () => customer.getInvoices({ page, size: pageSize, q: term, status: status || undefined }) })
  const cols: Column<customer.Invoice>[] = [{ key: 'reference', header: 'Invoice', render: (row) => <Link to={`/customer/invoices/${row.id}`} className="table-link">{row.reference}</Link> }, { key: 'description', header: 'Description', render: (row) => row.description }, { key: 'issued', header: 'Issued', render: (row) => date(row.issuedAt) }, { key: 'due', header: 'Due', render: (row) => date(row.dueAt) }, { key: 'amount', header: 'Amount', align: 'right', render: (row) => money(row.amount) }, { key: 'status', header: 'Status', render: (row) => <Status value={row.status} /> }]
  return <div className="customer-page"><Heading title="Invoices" description="Search and review invoices issued to your account." /><form className="list-toolbar" onSubmit={(event) => { event.preventDefault(); setPage(0); setTerm(search.trim()) }}><TextField label="Search invoices" placeholder="Reference or description" value={search} onChange={(event) => setSearch(event.target.value)} /><label className="field"><span>Status</span><select value={status} onChange={(event) => { setPage(0); setStatus(event.target.value) }}><option value="">All statuses</option><option>DRAFT</option><option>ISSUED</option><option>PAID</option><option>OVERDUE</option></select></label><Button type="submit" variant="secondary">Search</Button></form>
    {query.isLoading ? <LoadingState label="Loading invoices…" /> : query.error ? <QueryError error={query.error} retry={() => { void query.refetch() }} /> : <><div className="customer-panel"><DataTable rows={query.data?.content ?? []} columns={cols} getRowKey={(row) => row.id} emptyTitle="No matching invoices" emptyDescription="Try a different search or status filter." /></div><Pagination page={page} totalPages={query.data?.totalPages ?? 0} onPage={setPage} /></>}</div>
}

export function CustomerInvoiceDetailPage() {
  const { id = '' } = useParams(); const query = useQuery({ queryKey: [...qk.invoices, id], queryFn: () => customer.getInvoice(id), enabled: Boolean(id) })
  if (query.isLoading) return <LoadingState label="Loading invoice…" />
  if (query.error || !query.data) return <QueryError error={query.error} retry={() => { void query.refetch() }} />
  const invoice = query.data
  return <div className="customer-page"><Heading title={invoice.reference} description="Invoice details" action={<Button variant="secondary" onClick={() => customer.downloadInvoice(invoice)}>Download invoice</Button>} /><article className="customer-panel invoice-detail"><div><span>Description</span><strong>{invoice.description}</strong></div><div><span>Status</span><Status value={invoice.status} /></div><div><span>Amount due</span><strong>{money(invoice.amount)}</strong></div><div><span>Issued</span><strong>{date(invoice.issuedAt)}</strong></div><div><span>Due date</span><strong>{date(invoice.dueAt)}</strong></div><div><span>Created</span><strong>{date(invoice.createdAt)}</strong></div></article><Link to="/customer/invoices" className="back-link">← Back to invoices</Link></div>
}

const allowedExtensions = ['.pdf', '.png', '.jpg', '.jpeg', '.docx']
const uploadSchema = z.object({ file: z.custom<FileList>((value) => value instanceof FileList && value.length > 0, 'Choose a file').refine((files) => !files?.length || files[0].size <= 5 * 1024 * 1024, 'File must be 5 MB or smaller').refine((files) => !files?.length || allowedExtensions.some((ext) => files[0].name.toLowerCase().endsWith(ext)), 'Choose a PDF, PNG, JPEG or DOCX file') })
type UploadForm = z.infer<typeof uploadSchema>
export function CustomerDocumentsPage() {
  const [page, setPage] = useState(0); const [remove, setRemove] = useState<customer.DocumentItem | null>(null)
  const client = useQueryClient(); const notify = useNotifications().notify
  const query = useQuery({ queryKey: [...qk.documents, page], queryFn: () => customer.getDocuments(page, pageSize) })
  const form = useForm<UploadForm>({ resolver: zodResolver(uploadSchema) })
  const upload = useMutation({ mutationFn: customer.uploadDocument, onSuccess: () => { notify('Document uploaded', 'success'); form.reset(); void client.invalidateQueries({ queryKey: qk.documents }) }, onError: (error) => notify(getApiErrorMessage(error), 'error') })
  const deletion = useMutation({ mutationFn: customer.deleteDocument, onSuccess: () => { notify('Document deleted', 'success'); setRemove(null); void client.invalidateQueries({ queryKey: qk.documents }) }, onError: (error) => notify(getApiErrorMessage(error), 'error') })
  const cols: Column<customer.DocumentItem>[] = [{ key: 'name', header: 'Document', render: (item) => <><strong>{item.displayName}</strong><small className="table-subtext">{item.mimeType}</small></> }, { key: 'size', header: 'File size', render: (item) => formatBytes(item.fileSize) }, { key: 'date', header: 'Uploaded', render: (item) => date(item.createdAt) }, { key: 'actions', header: 'Actions', render: (item) => <span className="table-actions"><button className="text-button" onClick={() => void customer.downloadDocument(item).catch((error) => notify(getApiErrorMessage(error), 'error'))}>Download</button><button className="text-button text-button--danger" onClick={() => setRemove(item)}>Delete</button></span> }]
  return <div className="customer-page"><Heading title="Documents" description="Upload and manage documents in your secure library." /><form className="upload-panel" onSubmit={form.handleSubmit((values) => upload.mutate(values.file[0]))}><div><strong>Upload a document</strong><small>PDF, PNG, JPEG or DOCX · up to 5 MB</small></div><input type="file" accept=".pdf,.png,.jpg,.jpeg,.docx,application/pdf,image/png,image/jpeg,application/vnd.openxmlformats-officedocument.wordprocessingml.document" {...form.register('file')} aria-label="Choose document" /><Button type="submit" loading={upload.isPending}>Upload file</Button>{form.formState.errors.file && <span className="field-error">{form.formState.errors.file.message}</span>}</form>
    {query.isLoading ? <LoadingState label="Loading documents…" /> : query.error ? <QueryError error={query.error} retry={() => { void query.refetch() }} /> : <><div className="customer-panel"><DataTable rows={query.data?.content ?? []} columns={cols} getRowKey={(row) => row.id} emptyTitle="No documents yet" emptyDescription="Upload a PDF, image or DOCX document to get started." /></div><Pagination page={page} totalPages={query.data?.totalPages ?? 0} onPage={setPage} /></>}
    <ConfirmDialog open={Boolean(remove)} title="Delete this document?" description={`“${remove?.displayName ?? ''}” will be permanently removed from your library.`} confirmLabel="Delete document" busy={deletion.isPending} onCancel={() => setRemove(null)} onConfirm={() => remove && deletion.mutate(remove.id)} />
  </div>
}

const ticketSchema = z.object({ subject: z.string().trim().min(1, 'Enter a subject').max(255, 'Subject must be 255 characters or fewer') })
const messageSchema = z.object({ body: z.string().trim().min(1, 'Enter a message').max(5000, 'Message must be 5000 characters or fewer') })
export function CustomerSupportPage() {
  const client = useQueryClient(); const notify = useNotifications().notify; const navigate = useNavigate(); const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: [...qk.tickets, page], queryFn: () => customer.getTickets(page, pageSize) })
  const form = useForm<{ subject: string }>({ resolver: zodResolver(ticketSchema) })
  const create = useMutation({ mutationFn: customer.createTicket, onSuccess: (ticket) => { notify('Support ticket created', 'success'); form.reset(); void client.invalidateQueries({ queryKey: qk.tickets }); navigate(`/customer/support/${ticket.id}`) }, onError: (error) => notify(getApiErrorMessage(error), 'error') })
  const cols: Column<customer.TicketSummary>[] = [{ key: 'subject', header: 'Subject', render: (row) => <Link className="table-link" to={`/customer/support/${row.id}`}>{row.subject}</Link> }, { key: 'created', header: 'Created', render: (row) => date(row.createdAt) }, { key: 'updated', header: 'Last updated', render: (row) => date(row.updatedAt) }, { key: 'status', header: 'Status', render: (row) => <Status value={row.status} /> }]
  return <div className="customer-page"><Heading title="Support" description="Get help from the Nexa Services support team." /><form className="ticket-create customer-panel" onSubmit={form.handleSubmit((value) => create.mutate(value.subject))}><TextField label="What do you need help with?" placeholder="Briefly describe your request" error={form.formState.errors.subject?.message} {...form.register('subject')} /><Button type="submit" loading={create.isPending}>Create ticket</Button></form>{query.isLoading ? <LoadingState label="Loading tickets…" /> : query.error ? <QueryError error={query.error} retry={() => { void query.refetch() }} /> : <><div className="customer-panel"><DataTable rows={query.data?.content ?? []} columns={cols} getRowKey={(row) => row.id} emptyTitle="No support tickets" emptyDescription="Create a ticket above and our team will follow up." /></div><Pagination page={page} totalPages={query.data?.totalPages ?? 0} onPage={setPage} /></>}</div>
}

export function CustomerTicketDetailPage() {
  const { id = '' } = useParams(); const client = useQueryClient(); const notify = useNotifications().notify
  const query = useQuery({ queryKey: [...qk.tickets, id], queryFn: () => customer.getTicket(id), enabled: Boolean(id) })
  const form = useForm<{ body: string }>({ resolver: zodResolver(messageSchema) })
  const send = useMutation({ mutationFn: (body: string) => customer.postTicketMessage(id, body), onSuccess: () => { form.reset(); notify('Message sent', 'success'); void client.invalidateQueries({ queryKey: [...qk.tickets, id] }); void client.invalidateQueries({ queryKey: qk.tickets }) }, onError: (error) => notify(getApiErrorMessage(error), 'error') })
  useEffect(() => { if (query.data) document.title = `${query.data.subject} · Nexa Services` }, [query.data])
  if (query.isLoading) return <LoadingState label="Loading ticket…" />
  if (query.error || !query.data) return <QueryError error={query.error} retry={() => { void query.refetch() }} />
  const ticket = query.data
  return <div className="customer-page"><Heading title={ticket.subject} description={`Ticket opened ${date(ticket.createdAt)}`} action={<Status value={ticket.status} />} /><section className="customer-panel"><div className="ticket-messages">{ticket.messages.map((message) => <article className="ticket-message" key={message.id}><div><strong>{message.authorName}</strong><time>{new Date(message.createdAt).toLocaleString()}</time></div><p>{message.body}</p></article>)}{ticket.messages.length === 0 && <EmptyState title="No messages yet" description="Send a message to start the conversation." />}</div></section>{ticket.status !== 'CLOSED' ? <form className="customer-panel message-form" onSubmit={form.handleSubmit((value) => send.mutate(value.body))}><label className="field"><span>Your message</span><textarea rows={4} maxLength={5000} placeholder="Write a reply…" {...form.register('body')} /></label>{form.formState.errors.body && <span className="field-error">{form.formState.errors.body.message}</span>}<div className="form-actions"><Button type="submit" loading={send.isPending}>Send message</Button></div></form> : <p className="notice-panel">This ticket is closed and can no longer receive messages.</p>}<Link to="/customer/support" className="back-link">← Back to support</Link></div>
}

function Pagination({ page, totalPages, onPage }: { page: number; totalPages: number; onPage: (next: number) => void }) { return totalPages > 1 ? <nav className="pagination" aria-label="Pagination"><Button variant="secondary" disabled={page === 0} onClick={() => onPage(page - 1)}>Previous</Button><span>Page {page + 1} of {totalPages}</span><Button variant="secondary" disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>Next</Button></nav> : null }
function formatBytes(bytes: number) { return bytes < 1024 * 1024 ? `${(bytes / 1024).toFixed(0)} KB` : `${(bytes / (1024 * 1024)).toFixed(1)} MB` }

import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, Bold, Copy, Italic, Paperclip, Send, Sparkles } from 'lucide-react'
import { api, ApiError } from '../lib/api/client'
import type { Comment, CommentVisibility, Ticket, TicketStatus } from '../lib/api/types'
import { useAuth } from '../app/authContext'
import { useToast } from '../app/toastContext'
import { Avatar, CategoryTag, ConfirmDialog, ErrorBanner, PriorityDot, Skeleton, StatusPill } from '../components/Shared'
import { relativeTime, statusLabel } from './ticketUtils'

type ActivityFilter = 'ALL' | 'PUBLIC' | 'INTERNAL'

function CommentItem({ comment }: { comment: Comment }) {
  const internal = comment.commentVisibility === 'INTERNAL'
  return <article className={`comment-item ${internal ? 'comment-internal' : ''}`}>
    <Avatar name={comment.userName} />
    <div className="comment-body">
      <header><strong>{comment.userName}</strong>{internal && <span className="internal-label">Internal note</span>}<time dateTime={comment.createdAt}>{relativeTime(comment.createdAt)}</time></header>
      <p>{comment.message}</p>
    </div>
  </article>
}

export function TicketDetailPage() {
  const { id = '' } = useParams()
  const ticketId = Number(id)
  const { user } = useAuth()
  const navigate = useNavigate()
  const toast = useToast()
  const queryClient = useQueryClient()
  const [filter, setFilter] = useState<ActivityFilter>('ALL')
  const [reply, setReply] = useState('')
  const [visibility, setVisibility] = useState<CommentVisibility>('PUBLIC')
  const [canned, setCanned] = useState('')
  const [confirmCancel, setConfirmCancel] = useState(false)
  const ticketQuery = useQuery({
    queryKey: ['ticket', ticketId],
    queryFn: () => api.getTicket(ticketId),
    enabled: Number.isInteger(ticketId) && ticketId > 0,
  })
  const commentsQuery = useQuery({ queryKey: ['comments', ticketId], queryFn: () => api.getComments(ticketId), enabled: Number.isInteger(ticketId) && ticketId > 0 })
  const usersQuery = useQuery({ queryKey: ['users'], queryFn: api.getUsers, enabled: user?.role !== 'EMPLOYEE' })
  const categoriesQuery = useQuery({ queryKey: ['categories'], queryFn: api.getCategories })
  const isEmployee = user?.role === 'EMPLOYEE'

  const updateStatus = useMutation({
    mutationFn: (status: TicketStatus) => api.updateTicketStatus(ticketId, { status }),
    onMutate: async (status) => {
      await queryClient.cancelQueries({ queryKey: ['ticket', ticketId] })
      const previous = queryClient.getQueryData<Ticket>(['ticket', ticketId])
      if (previous) queryClient.setQueryData(['ticket', ticketId], { ...previous, status, updatedAt: new Date().toISOString() })
      return { previous }
    },
    onError: (error, _status, context) => {
      queryClient.setQueryData(['ticket', ticketId], context?.previous)
      toast(error instanceof ApiError ? error.message : 'Ticket status could not be updated.', 'error')
    },
    onSuccess: () => { toast('Save changes'); queryClient.invalidateQueries({ queryKey: ['tickets'] }) },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['ticket', ticketId] }),
  })
  const assignTicket = useMutation({
    mutationFn: (supportUserId: number) => api.assignTicket(ticketId, { supportUserId }),
    onSuccess: async () => { toast('Save changes'); await queryClient.invalidateQueries({ queryKey: ['ticket', ticketId] }); await queryClient.invalidateQueries({ queryKey: ['tickets'] }) },
    onError: (error) => toast(error instanceof ApiError ? error.message : 'The ticket could not be assigned.', 'error'),
  })
  const addComment = useMutation({
    mutationFn: () => api.addComment(ticketId, { message: reply.trim(), commentVisibility: visibility }),
    onSuccess: async () => {
      setReply('')
      setCanned('')
      toast(visibility === 'PUBLIC' ? 'Reply to user' : 'Add internal note')
      await queryClient.invalidateQueries({ queryKey: ['comments', ticketId] })
    },
    onError: (error) => toast(error instanceof ApiError ? error.message : 'Your comment could not be added.', 'error'),
  })
  const cancelTicket = useMutation({
    mutationFn: () => api.cancelTicket(ticketId),
    onSuccess: async () => {
      toast('Cancel ticket')
      setConfirmCancel(false)
      await queryClient.invalidateQueries({ queryKey: ['tickets'] })
      navigate('/tickets')
    },
    onError: (error) => toast(error instanceof ApiError ? error.message : 'Ticket could not be cancelled.', 'error'),
  })

  const ticket = ticketQuery.data
  const comments = useMemo(() => {
    const all = [...(commentsQuery.data ?? [])].sort((a, b) => a.createdAt.localeCompare(b.createdAt))
    const visible = isEmployee ? all.filter((comment) => comment.commentVisibility === 'PUBLIC') : all
    return filter === 'ALL' ? visible : visible.filter((comment) => comment.commentVisibility === filter)
  }, [commentsQuery.data, filter, isEmployee])

  if (ticketQuery.isLoading) return <div className="page-stack"><Skeleton rows={6} /></div>
  if (ticketQuery.isError) return <div className="page-stack"><Link className="back-link" to="/tickets"><ArrowLeft size={16} />Back to tickets</Link><ErrorBanner message={ticketQuery.error instanceof Error ? ticketQuery.error.message : 'Ticket could not be loaded.'} /></div>
  if (!ticket) return <ErrorBanner message="This ticket could not be found." />

  const assignableUsers = usersQuery.data?.filter(
    (item) => (item.role === 'SUPPORT' || item.role === 'EMPLOYEE') && item.status === 'ACTIVE',
  ) ?? []
  const visibleFilters: ActivityFilter[] = isEmployee ? ['ALL', 'PUBLIC'] : ['ALL', 'PUBLIC', 'INTERNAL']

  async function copyLink() {
    try {
      await navigator.clipboard.writeText(window.location.href)
      toast('Copy link')
    } catch {
      toast('Clipboard access is unavailable in this browser.', 'error')
    }
  }

  function formatSelection(tag: string) {
    const textarea = document.getElementById('reply-editor') as HTMLTextAreaElement | null
    if (!textarea) return
    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const selected = reply.slice(start, end)
    if (!selected) return
    const next = `${reply.slice(0, start)}${tag}${selected}${tag}${reply.slice(end)}`
    setReply(next)
  }

  return <div className="page-stack ticket-detail-page">
    <nav className="breadcrumbs" aria-label="Breadcrumb"><Link to="/tickets">Tickets</Link><span>/</span><strong>{ticket.ticketNumber}</strong></nav>
    <div className="detail-heading">
      <div>
        <p className="eyebrow">Ticket {ticket.ticketNumber}</p>
        <h1>{ticket.title}</h1>
        <div className="detail-subhead"><StatusPill status={ticket.status} /><PriorityDot priority={ticket.priority} showLabel /><CategoryTag name={ticket.categoryName} /></div>
      </div>
      <div className="detail-actions"><button className="button button-secondary" onClick={copyLink}><Copy size={16} />Copy link</button>
        <details className="more-menu"><summary className="button button-secondary">More</summary><div className="more-menu-panel">
          {user?.role === 'ADMIN' && !['CLOSED', 'CANCELLED'].includes(ticket.status)
            ? <button onClick={() => setConfirmCancel(true)}>Cancel ticket</button>
            : <span>Attachments are not supported by the current API.</span>}
        </div></details></div>
    </div>
    {usersQuery.isError && user?.role !== 'EMPLOYEE' && <ErrorBanner message={usersQuery.error instanceof Error ? usersQuery.error.message : 'Users could not be loaded.'} />}
    {categoriesQuery.isError && <ErrorBanner message={categoriesQuery.error instanceof Error ? categoriesQuery.error.message : 'Categories could not be loaded.'} />}

    <div className="detail-layout">
      <div className="detail-primary">
        <section className="card detail-card">
          <div className="section-title"><h2>Description</h2><span className="muted">{relativeTime(ticket.createdAt)}</span></div>
          <p className="description-copy">{ticket.description}</p>
          <div className="attachment-note detail-attachment"><Paperclip size={16} /><span>Attachments are not available in the current API.</span></div>
        </section>

        <section className="card detail-card activity-card">
          <div className="section-title"><div><h2>Activity</h2><p className="muted">Updates and conversations on this request</p></div></div>
          <div className="tabs" role="tablist" aria-label="Filter comments">
            {visibleFilters.map((value) => <button key={value} role="tab" aria-selected={filter === value} className={filter === value ? 'tab-active' : ''} onClick={() => setFilter(value)}>
              {value === 'ALL' ? 'All' : value === 'PUBLIC' ? 'Public' : 'Internal notes'}
            </button>)}
          </div>
          {commentsQuery.isError && <ErrorBanner message={commentsQuery.error instanceof Error ? commentsQuery.error.message : 'Comments could not be loaded.'} />}
          {commentsQuery.isLoading ? <Skeleton rows={3} /> : comments.length ? <div className="comment-list">{comments.map((comment) => <CommentItem key={comment.id} comment={comment} />)}</div>
            : <p className="muted activity-empty">No comments in this view yet.</p>}
        </section>

        <section className={`card reply-card ${visibility === 'INTERNAL' ? 'reply-internal' : ''}`}>
          <div className="reply-header"><div><h2>{visibility === 'PUBLIC' ? 'Reply to user' : 'Add internal note'}</h2><p className="muted">{visibility === 'PUBLIC' ? 'This message will be visible to the requester.' : 'Only support staff and admins should see this note.'}</p></div>
            <label className="sr-only" htmlFor="canned-replies">Choose a canned reply</label><select id="canned-replies" value={canned} onChange={(event) => { setCanned(event.target.value); if (event.target.value) setReply(event.target.value) }}><option value="">Canned reply…</option><option value="Thanks for letting us know. We are looking into this and will update you soon.">We are looking into it</option><option value="This request has been resolved. Please let us know if you need anything else.">Issue resolved</option></select>
          </div>
          <div className="editor-toolbar"><button className="icon-button" aria-label="Bold selected text" onClick={() => formatSelection('**')}><Bold size={16} /></button><button className="icon-button" aria-label="Italicize selected text" onClick={() => formatSelection('_')}><Italic size={16} /></button><span className="toolbar-help"><Sparkles size={14} />Markdown formatting supported</span></div>
          <label className="sr-only" htmlFor="reply-editor">Write your response</label>
          <textarea id="reply-editor" rows={4} maxLength={2000} value={reply} onChange={(event) => setReply(event.target.value)} placeholder={visibility === 'PUBLIC' ? 'Write a helpful response…' : 'Add context for your team…'} />
          <div className="reply-footer"><button className="button button-secondary attachment-disabled" disabled title="File uploads are not available in the backend API"><Paperclip size={16} />Attach file</button>
            <div className="reply-submit-group">
              {!isEmployee && <button className={`button ${visibility === 'INTERNAL' ? 'button-note' : 'button-secondary'}`} onClick={() => setVisibility(visibility === 'PUBLIC' ? 'INTERNAL' : 'PUBLIC')}>{visibility === 'PUBLIC' ? 'Add internal note' : 'Reply to user'}</button>}
              <button className={`button ${visibility === 'PUBLIC' ? 'button-danger' : 'button-note'}`} disabled={!reply.trim() || addComment.isPending} onClick={() => addComment.mutate()}><Send size={15} />{visibility === 'PUBLIC' ? 'Reply to user' : 'Add internal note'}</button>
            </div>
          </div>
          {isEmployee && <p className="muted internal-unavailable">Internal notes are available to support staff and admins.</p>}
        </section>
      </div>

      <aside className="card details-panel">
        <div className="section-title"><h2>Details</h2></div>
        <label className="detail-field">Status<select value={ticket.status} disabled={isEmployee || updateStatus.isPending} onChange={(event) => updateStatus.mutate(event.target.value as TicketStatus)}>
          {Object.entries(statusLabel).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select></label>
        <div className="detail-field"><span>Assignee</span>
          {usersQuery.isLoading ? <Skeleton rows={1} /> : <select value={ticket.assignedToId ?? ''} disabled={assignTicket.isPending || usersQuery.isError || isEmployee || ticket.status === 'CLOSED' || ticket.status === 'CANCELLED'} onChange={(event) => { if (event.target.value) assignTicket.mutate(Number(event.target.value)) }}>
            <option value="">Unassigned</option>{assignableUsers.map((assignee) => <option value={assignee.id} key={assignee.id}>{assignee.firstName} {assignee.lastName} ({assignee.role === 'SUPPORT' ? 'Support' : 'Employee'})</option>)}
          </select>}
          {user?.role === 'SUPPORT' && <button className="text-button assign-self" onClick={() => assignTicket.mutate(user.id)}>Assign to me</button>}
        </div>
        <div className="detail-field"><span>Reporter</span><div className="detail-value"><Avatar name={ticket.createdByName} size="small" />{ticket.createdByName}</div></div>
        <label className="detail-field">Priority<select value={ticket.priority} disabled title="Priority updates are not supported by the backend API">
          {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((priority) => <option value={priority} key={priority}>{priority}</option>)}
        </select><small className="muted">Editing not supported by API</small></label>
        <label className="detail-field">Category<select value={ticket.categoryId} disabled title="Category updates are not supported by the backend API">
          {categoriesQuery.data?.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
        </select><small className="muted">Editing not supported by API</small></label>
        <div className="detail-field"><span>Created</span><time>{new Date(ticket.createdAt).toLocaleString()}</time></div>
        <div className="detail-field"><span>Updated</span><time>{ticket.updatedAt ? new Date(ticket.updatedAt).toLocaleString() : '—'}</time></div>
      </aside>
    </div>
    {confirmCancel && <ConfirmDialog title="Cancel this ticket?" description={`This will mark ${ticket.ticketNumber} as cancelled.`} confirmLabel="Cancel ticket" onClose={() => setConfirmCancel(false)} onConfirm={() => cancelTicket.mutate()} />}
  </div>
}

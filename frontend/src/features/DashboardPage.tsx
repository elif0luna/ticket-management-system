import { Suspense, lazy, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowUpRight, MessageCircle, TicketCheck } from 'lucide-react'
import { api } from '../lib/api/client'
import type { Comment, Ticket } from '../lib/api/types'
import { useAuth } from '../app/authContext'
import { Avatar, CategoryTag, ErrorBanner, PriorityDot, Skeleton, StatCard, StatusPill } from '../components/Shared'
import { categoryChartData, getTicketsForUser, isOpen, relativeTime, resolvedThisWeek } from './ticketUtils'

const emptyTickets: Ticket[] = []
const CategoryBarChart = lazy(async () => {
  const module = await import('./CategoryBarChart')
  return { default: module.CategoryBarChart }
})

export function DashboardPage() {
  const { user } = useAuth()
  const ticketsQuery = useQuery({ queryKey: ['tickets'], queryFn: () => getTicketsForUser(user) })
  const tickets = ticketsQuery.data ?? emptyTickets
  const commentsQuery = useQuery({
    queryKey: ['recent-comments', tickets.map((ticket) => ticket.id).join(',')],
    queryFn: async () => {
      const lists = await Promise.all(tickets.slice(0, 8).map((ticket) => api.getComments(ticket.id)))
      return lists.flat()
        .filter((comment) => user?.role !== 'EMPLOYEE' || comment.commentVisibility === 'PUBLIC')
        .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
        .slice(0, 5)
    },
    enabled: tickets.length > 0,
  })

  const openCount = tickets.filter(isOpen).length
  const inProgressCount = tickets.filter((ticket) => ['IN_PROGRESS', 'WAITING_FOR_USER'].includes(ticket.status)).length
  const unassignedCount = tickets.filter((ticket) => !ticket.assignedToId && isOpen(ticket)).length
  const resolvedCount = resolvedThisWeek(tickets)
  const chartData = useMemo(() => categoryChartData(tickets), [tickets])
  const assigned = tickets.filter((ticket) => ticket.assignedToId === user?.id).slice(0, 5)
  const [todayLabel] = useState(() => new Intl.DateTimeFormat('en', { weekday: 'long', month: 'long', day: 'numeric' }).format(new Date()))

  if (ticketsQuery.isError) return <ErrorBanner message={ticketsQuery.error instanceof Error ? ticketsQuery.error.message : 'Dashboard data could not be loaded.'} />

  return <div className="page-stack">
    <div className="page-heading dashboard-heading">
      <div><p className="eyebrow">{todayLabel}</p><h1>Good morning, {user?.email.split('@')[0] ?? 'there'}.</h1><p className="page-intro">Here’s a little snapshot of your support desk.</p></div>
      <Link to="/tickets" className="text-button">View all tickets <ArrowUpRight size={16} /></Link>
    </div>
    <div className="stats-grid">
      <StatCard label="Open" value={openCount} detail="Requests needing attention" />
      <StatCard label="In progress" value={inProgressCount} detail="Being worked on" />
      <StatCard label="Unassigned" value={unassignedCount} detail="Waiting for an owner" highlight />
      <StatCard label="Resolved this week" value={resolvedCount} detail="Nicely done, team" />
    </div>

    <div className="dashboard-grid">
      <section className="card chart-card">
        <div className="section-title"><div><p className="eyebrow">At a glance</p><h2>Tickets by category</h2></div><span className="chart-period">All time</span></div>
        {ticketsQuery.isLoading ? <Skeleton rows={5} /> : chartData.length
          ? <div className="chart-container"><Suspense fallback={<Skeleton rows={5} />}><CategoryBarChart data={chartData} /></Suspense></div>
          : <p className="muted chart-empty">Category totals will appear when tickets are available.</p>}
      </section>

      <section className="card comments-panel">
        <div className="section-title"><div><p className="eyebrow">The latest</p><h2>Recent comments</h2></div><MessageCircle size={19} /></div>
        {commentsQuery.isError && <ErrorBanner message={commentsQuery.error instanceof Error ? commentsQuery.error.message : 'Recent comments could not be loaded.'} />}
        {commentsQuery.isLoading ? <Skeleton rows={4} /> : commentsQuery.data?.length
          ? <div className="recent-comments">{commentsQuery.data.map((comment: Comment) => <Link className="recent-comment" to={`/tickets/${comment.ticketId}`} key={comment.id}>
            <Avatar name={comment.userName} size="small" /><div><strong>{comment.userName}</strong><p>{comment.message}</p><small>{relativeTime(comment.createdAt)} · {comment.commentVisibility === 'INTERNAL' ? 'Internal note' : 'Public reply'}</small></div>
          </Link>)}</div>
          : <p className="muted chart-empty">No recent comments yet.</p>}
      </section>
    </div>

    <section className="card dashboard-table">
      <div className="section-title"><div><p className="eyebrow">Your queue</p><h2>Assigned to me</h2></div><Link to="/tickets?queue=assigned" className="text-button">See all <ArrowUpRight size={15} /></Link></div>
      {ticketsQuery.isLoading ? <Skeleton rows={3} /> : assigned.length
        ? <div className="table-scroll"><table className="ticket-table dashboard-ticket-table">
          <thead><tr><th>Key</th><th>Summary</th><th>Priority</th><th>Status</th><th>Category</th><th>Updated</th></tr></thead>
          <tbody>{assigned.map((ticket) => <tr key={ticket.id}><td><Link className="ticket-key" to={`/tickets/${ticket.id}`}>{ticket.ticketNumber}</Link></td>
            <td><Link className="ticket-summary" to={`/tickets/${ticket.id}`}>{ticket.title}</Link><small className="reporter-line">by {ticket.createdByName}</small></td>
            <td><PriorityDot priority={ticket.priority} /></td><td><StatusPill status={ticket.status} /></td>
            <td><CategoryTag name={ticket.categoryName} /></td><td className="updated-cell">{relativeTime(ticket.updatedAt ?? ticket.createdAt)}</td></tr>)}</tbody>
        </table></div>
        : <div className="dashboard-empty"><TicketCheck size={20} /><span>No tickets are assigned to you right now.</span><Link to="/tickets">Browse tickets</Link></div>}
    </section>
    <p className="table-api-note">The dashboard summarizes the ticket and comment records exposed by the current API; there is no dedicated analytics endpoint.</p>
  </div>
}

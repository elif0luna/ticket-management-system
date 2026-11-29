import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { api, ApiError } from '../lib/api/client'
import type { UpdateUserRequest, UserRole } from '../lib/api/types'
import { useAuth } from '../app/authContext'
import { useToast } from '../app/toastContext'
import { Avatar, ErrorBanner, PriorityDot, Skeleton, StatusPill } from '../components/Shared'
import { getTicketsForUser, relativeTime } from './ticketUtils'
import { Link } from 'react-router-dom'

const profileSchema = z.object({
  firstName: z.string().trim().min(1, 'Enter your first name.').max(100, 'Keep the name under 100 characters.'),
  lastName: z.string().trim().min(1, 'Enter your last name.').max(100, 'Keep the name under 100 characters.'),
  email: z.string().trim().email('Enter a valid email address.'),
  department: z.string().trim().min(1, 'Enter your department.'),
})

type ProfileValues = z.infer<typeof profileSchema>

export function ProfilePage() {
  const { user, signOutAllSessions } = useAuth()
  const toast = useToast()
  const [error, setError] = useState('')
  const selfQuery = useQuery({ queryKey: ['current-user'], queryFn: api.getCurrentUser, enabled: !!user })
  const ticketsQuery = useQuery({ queryKey: ['tickets'], queryFn: () => getTicketsForUser(user) })
  const profile = selfQuery.data
  const editableByBackend = user?.role === 'ADMIN'
  const form = useForm<ProfileValues>({
    resolver: zodResolver(profileSchema),
    values: {
      firstName: profile?.firstName ?? user?.firstName ?? '',
      lastName: profile?.lastName ?? user?.lastName ?? '',
      email: profile?.email ?? user?.email ?? '',
      department: profile?.department ?? '',
    },
  })

  const myTickets = useMemo(() => (ticketsQuery.data ?? []).filter((ticket) =>
    ticket.createdById === user?.id || ticket.assignedToId === user?.id), [ticketsQuery.data, user?.id])
  const assignedCount = (ticketsQuery.data ?? []).filter((ticket) => ticket.assignedToId === user?.id).length
  const resolvedCount = myTickets.filter((ticket) => ticket.status === 'RESOLVED' || ticket.status === 'CLOSED').length

  async function save(values: ProfileValues) {
    setError('')
    if (!editableByBackend) {
      setError('Only administrators can update profiles through the current API. Ask an administrator to update your profile.')
      return
    }
    const body: UpdateUserRequest = { ...values, role: profile?.role ?? user?.role as UserRole }
    try {
      if (editableByBackend && profile) await api.updateUser(profile.id, body)
      toast('Save changes')
      await selfQuery.refetch()
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : 'Profile changes could not be saved.')
    }
  }

  const recent = [...myTickets].sort((a, b) => (b.updatedAt ?? b.createdAt).localeCompare(a.updatedAt ?? a.createdAt)).slice(0, 5)

  async function signOutEverywhere() {
    try {
      await signOutAllSessions()
      toast('Sign out all sessions')
    } catch (cause) {
      toast(cause instanceof ApiError ? cause.message : 'Could not revoke every session.', 'error')
    }
  }

  return <div className="page-stack">
    <div className="page-heading"><div><p className="eyebrow">Your account</p><h1>Profile</h1><p className="page-intro">Your details and recent work.</p></div></div>
    {selfQuery.isError && <ErrorBanner message={selfQuery.error instanceof Error ? selfQuery.error.message : 'Profile details could not be loaded.'} />}
    {error && <ErrorBanner message={error} onDismiss={() => setError('')} />}
    <div className="profile-layout">
      <section className="card profile-card">
        <div className="profile-identity"><Avatar name={profile ? `${profile.firstName} ${profile.lastName}` : user?.email ?? 'User'} /><div>
          <h2>{profile ? `${profile.firstName} ${profile.lastName}` : user?.email.split('@')[0]}</h2><p>{profile?.email ?? user?.email}</p>
        </div><span className="role-pill">{profile?.role ?? user?.role}</span></div>
        <form className="form-grid profile-form" onSubmit={form.handleSubmit(save)} noValidate>
          <label className="field">First name<input {...form.register('firstName')} disabled={!editableByBackend} />{form.formState.errors.firstName && <small className="field-error">{form.formState.errors.firstName.message}</small>}</label>
          <label className="field">Last name<input {...form.register('lastName')} disabled={!editableByBackend} />{form.formState.errors.lastName && <small className="field-error">{form.formState.errors.lastName.message}</small>}</label>
          <label className="field field-wide">Email<input type="email" {...form.register('email')} disabled={!editableByBackend} />{form.formState.errors.email && <small className="field-error">{form.formState.errors.email.message}</small>}</label>
          <label className="field field-wide">Department<input {...form.register('department')} disabled={!editableByBackend} />{form.formState.errors.department && <small className="field-error">{form.formState.errors.department.message}</small>}</label>
          <div className="profile-actions field-wide">
            <button type="submit" className="button button-danger" disabled={!editableByBackend || form.formState.isSubmitting}>Save changes</button>
            <Link to="/forgot-password" className="button button-secondary">Change password</Link>
          </div>
          {!editableByBackend && <small className="muted field-wide">Profile updates are not available for this role in the current API.</small>}
        </form>
      </section>

      <section className="card profile-activity">
        <div className="section-title"><div><p className="eyebrow">Your activity</p><h2>Recent tickets</h2></div></div>
        <div className="profile-counts"><div><strong>{assignedCount}</strong><span>Assigned</span></div><div><strong>{resolvedCount}</strong><span>Resolved</span></div></div>
        {ticketsQuery.isLoading ? <Skeleton rows={3} /> : ticketsQuery.isError
          ? <ErrorBanner message={ticketsQuery.error instanceof Error ? ticketsQuery.error.message : 'Ticket activity could not be loaded.'} />
          : recent.length ? <div className="profile-ticket-list">{recent.map((ticket) => <Link to={`/tickets/${ticket.id}`} className="profile-ticket-row" key={ticket.id}>
            <span><strong>{ticket.ticketNumber}</strong><small>{ticket.title}</small></span><StatusPill status={ticket.status} /><span className="profile-priority"><PriorityDot priority={ticket.priority} /><small>{relativeTime(ticket.updatedAt ?? ticket.createdAt)}</small></span>
          </Link>)}</div>
            : <p className="muted profile-api-note">No tickets are associated with this account yet.</p>}
      </section>
    </div>
    <section className="card profile-session-actions">
      <div><h2>Session security</h2><p className="muted">End every other active session for your account.</p></div>
      <button className="button button-secondary" onClick={() => void signOutEverywhere()}>Sign out all sessions</button>
    </section>
  </div>
}

import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { api, ApiError } from '../lib/api/client'
import type { Category, User, UserRole } from '../lib/api/types'
import { useToast } from '../app/toastContext'
import { Avatar, ConfirmDialog, EmptyState, ErrorBanner, Skeleton } from '../components/Shared'

const categorySchema = z.object({ name: z.string().trim().min(1, 'Enter a category name.').max(100, 'Keep the name under 100 characters.') })
export function CategoriesAdminPage() {
  const client = useQueryClient()
  const toast = useToast()
  const [editId, setEditId] = useState<number | null>(null)
  const [editName, setEditName] = useState('')
  const [error, setError] = useState('')
  const [confirmCategory, setConfirmCategory] = useState<Category | null>(null)
  const categories = useQuery({ queryKey: ['categories'], queryFn: api.getCategories })
  const form = useForm<{ name: string }>({ resolver: zodResolver(categorySchema), defaultValues: { name: '' } })
  const create = useMutation({
    mutationFn: api.createCategory,
    onSuccess: async () => { form.reset(); toast('Add category'); await client.invalidateQueries({ queryKey: ['categories'] }) },
    onError: (cause) => setError(cause instanceof ApiError ? cause.message : 'Category could not be added.'),
  })
  const rename = useMutation({
    mutationFn: ({ id, name }: { id: number; name: string }) => api.updateCategory(id, { name }),
    onSuccess: async () => { setEditId(null); toast('Save changes'); await client.invalidateQueries({ queryKey: ['categories'] }); await client.invalidateQueries({ queryKey: ['tickets'] }) },
    onError: (cause) => setError(cause instanceof ApiError ? cause.message : 'Category could not be updated.'),
  })
  const deactivate = useMutation({
    mutationFn: (category: Category) => api.setCategoryStatus(category.id, { status: !category.active }),
    onSuccess: async (_, category) => { setConfirmCategory(null); toast(category.active ? 'Deactivate category' : 'Activate category'); await client.invalidateQueries({ queryKey: ['categories'] }) },
    onError: (cause) => setError(cause instanceof ApiError ? cause.message : 'Category status could not be changed.'),
  })

  return <div className="page-stack">
    <div className="page-heading"><div><p className="eyebrow">Workspace settings</p><h1>Categories</h1><p className="page-intro">Keep support requests organized by team or topic.</p></div></div>
    {error && <ErrorBanner message={error} onDismiss={() => setError('')} />}
    <section className="card admin-card">
      <div className="section-title"><div><h2>Add a category</h2><p className="muted">New categories are available immediately.</p></div></div>
      <form className="inline-add-form" onSubmit={form.handleSubmit((value) => create.mutate(value))} noValidate>
        <label className="sr-only" htmlFor="new-category">Category name</label><input id="new-category" placeholder="e.g. Network & connectivity" maxLength={100} {...form.register('name')} />
        <button className="button button-danger" disabled={create.isPending}>Add category</button>
        {form.formState.errors.name && <small className="field-error">{form.formState.errors.name.message}</small>}
      </form>
    </section>
    <section className="card admin-card">
      <div className="section-title"><div><h2>All categories</h2><p className="muted">Inactive categories are hidden from new ticket forms.</p></div><span className="count-badge">{categories.data?.length ?? 0}</span></div>
      {categories.isError && <ErrorBanner message={categories.error instanceof Error ? categories.error.message : 'Categories could not be loaded.'} />}
      {categories.isLoading ? <Skeleton rows={5} /> : categories.data?.length ? <div className="admin-list">
        {categories.data.map((category) => <div className="admin-row" key={category.id}>
          <div className="admin-row-main"><span className="category-swatch">{category.name.slice(0, 1).toUpperCase()}</span>
            {editId === category.id ? <input autoFocus value={editName} onChange={(event) => setEditName(event.target.value)} aria-label={`Rename ${category.name}`} />
              : <div><strong>{category.name}</strong><small>{category.active ? 'Active' : 'Inactive'}</small></div>}
          </div>
          <div className="admin-row-actions">
            {editId === category.id ? <>
              <button className="button button-secondary button-compact" onClick={() => rename.mutate({ id: category.id, name: editName.trim() })} disabled={!editName.trim() || rename.isPending}>Save changes</button>
              <button className="text-button" onClick={() => setEditId(null)}>Cancel</button>
            </> : <>
              <button className="text-button" onClick={() => { setEditId(category.id); setEditName(category.name) }}>Rename</button>
              <button className={`text-button ${category.active ? 'text-danger' : ''}`} onClick={() => category.active ? setConfirmCategory(category) : deactivate.mutate(category)}>{category.active ? 'Deactivate' : 'Activate'}</button>
            </>}
          </div>
        </div>)}
      </div> : <EmptyState title="No categories yet" description="Add one above to make it easier to route requests." />}
      <p className="table-api-note">The API supports deactivation, not permanent deletion. Deactivate a category to remove it from new ticket forms.</p>
    </section>
    {confirmCategory && <ConfirmDialog title="Deactivate category?" description={`“${confirmCategory.name}” will no longer be available for new tickets. Existing tickets keep their category.`} confirmLabel="Deactivate category" onClose={() => setConfirmCategory(null)} onConfirm={() => deactivate.mutate(confirmCategory)} />}
  </div>
}

export function UsersAdminPage() {
  const client = useQueryClient()
  const toast = useToast()
  const [error, setError] = useState('')
  const users = useQuery({ queryKey: ['users'], queryFn: api.getUsers })
  const updateRole = useMutation({
    mutationFn: ({ user, role }: { user: User; role: UserRole }) => api.updateUser(user.id, {
      firstName: user.firstName,
      lastName: user.lastName,
      email: user.email,
      department: user.department,
      role,
    }),
    onSuccess: async () => { toast('Save changes'); await client.invalidateQueries({ queryKey: ['users'] }) },
    onError: (cause) => setError(cause instanceof ApiError ? cause.message : 'User role could not be changed.'),
  })
  const updateStatus = useMutation({
    mutationFn: ({ userId, status }: { userId: number; status: User['status'] }) =>
      api.setUserStatus(userId, { status }),
    onSuccess: async (_, { status }) => {
      toast(status === 'ACTIVE' ? 'User approved and activated' : 'User deactivated')
      await client.invalidateQueries({ queryKey: ['users'] })
    },
    onError: (cause) => setError(cause instanceof ApiError ? cause.message : 'User status could not be changed.'),
  })
  const reviewRoleRequest = useMutation({
    mutationFn: ({ userId, approved }: { userId: number; approved: boolean }) =>
      api.reviewUserRoleRequest(userId, { approved }),
    onSuccess: async (_, { approved }) => {
      toast(approved ? 'Approve Support request' : 'Decline Support request')
      await client.invalidateQueries({ queryKey: ['users'] })
    },
    onError: (cause) => setError(cause instanceof ApiError ? cause.message : 'Support role request could not be reviewed.'),
  })

  return <div className="page-stack">
    <div className="page-heading"><div><p className="eyebrow">Workspace settings</p><h1>Users</h1><p className="page-intro">Manage team roles and review Support access requests.</p></div></div>
    {error && <ErrorBanner message={error} onDismiss={() => setError('')} />}
    <section className="card admin-card">
      <div className="section-title"><div><h2>Team members</h2><p className="muted">New accounts start as inactive Employees and require admin approval to sign in or receive Support access.</p></div><span className="count-badge">{users.data?.length ?? 0}</span></div>
      {users.isError && <ErrorBanner message={users.error instanceof Error ? users.error.message : 'Users could not be loaded.'} />}
      {users.isLoading ? <Skeleton rows={5} /> : users.data?.length ? <div className="admin-list user-list">
        {users.data.map((person) => <div className="admin-row" key={person.id}>
          <div className="admin-row-main"><Avatar name={`${person.firstName} ${person.lastName}`} /><div><strong>{person.firstName} {person.lastName}</strong><small>{person.email} · {person.department}</small>
            {person.requestedRole === 'SUPPORT' && <small className="field-error">Support access requested</small>}
          </div></div>
          <div className="user-role-actions"><span className={`user-status ${person.status === 'ACTIVE' ? 'user-active' : ''}`}>{person.status.toLowerCase()}</span>
            <button
              className={`button button-compact ${person.status === 'ACTIVE' ? 'button-secondary' : ''}`}
              disabled={updateStatus.isPending}
              onClick={() => updateStatus.mutate({ userId: person.id, status: person.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' })}
            >
              {person.status === 'ACTIVE' ? 'Deactivate' : 'Approve / Activate'}
            </button>
            {person.requestedRole === 'SUPPORT' && <>
              <button className="button button-secondary button-compact" disabled={reviewRoleRequest.isPending || person.status !== 'ACTIVE'} title={person.status !== 'ACTIVE' ? 'Approve/activate the user first.' : undefined} onClick={() => reviewRoleRequest.mutate({ userId: person.id, approved: true })}>Approve Support</button>
              <button className="text-button text-danger" disabled={reviewRoleRequest.isPending} onClick={() => reviewRoleRequest.mutate({ userId: person.id, approved: false })}>Decline</button>
            </>}
            <label className="sr-only" htmlFor={`role-${person.id}`}>Role for {person.firstName} {person.lastName}</label>
            <select id={`role-${person.id}`} value={person.role} disabled={updateRole.isPending || person.status !== 'ACTIVE'} onChange={(event) => updateRole.mutate({ user: person, role: event.target.value as UserRole })}>
              <option value="EMPLOYEE">Employee</option><option value="SUPPORT">Support</option><option value="ADMIN">Admin</option>
            </select>
          </div>
        </div>)}
      </div> : <EmptyState title="No users found" description="Users can create accounts from the registration page." />}
    </section>
  </div>
}

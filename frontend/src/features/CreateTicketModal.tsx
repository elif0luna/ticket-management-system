import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { api, ApiError } from '../lib/api/client'
import { useAuth } from '../app/authContext'
import { useToast } from '../app/toastContext'
import { useCreateTicketDialog } from '../components/CreateTicketDialogContext'
import { ErrorBanner } from '../components/Shared'

const schema = z.object({
  title: z.string().trim().min(1, 'Enter a short title.').max(100, 'Keep the title under 100 characters.'),
  categoryId: z.coerce.number().int().positive('Choose a category.'),
  priority: z.enum(['LOW', 'MEDIUM', 'HIGH']),
  description: z.string().trim().min(1, 'Describe what happened and what you need.').max(2000, 'Keep the description under 2,000 characters.'),
})

type FormInput = z.input<typeof schema>
type FormValues = z.output<typeof schema>

export function CreateTicketModal() {
  const { open, close } = useCreateTicketDialog()
  const navigate = useNavigate()
  const toast = useToast()
  const { user } = useAuth()
  const categories = useQuery({ queryKey: ['categories'], queryFn: api.getCategories })
  const form = useForm<FormInput, unknown, FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { title: '', categoryId: 0, priority: 'MEDIUM', description: '' },
  })

  if (!open) return null

  const submit = form.handleSubmit(async (values) => {
    if (!user) return
    try {
      const ticket = await api.createTicket(values)
      toast('Create ticket')
      close()
      navigate(`/tickets/${ticket.id}`)
    } catch (error) {
      form.setError('root', { message: error instanceof ApiError ? error.message : 'The ticket could not be created. Try again.' })
    }
  })

  return <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && close()}>
    <section className="create-modal" role="dialog" aria-modal="true" aria-labelledby="create-ticket-title">
      <div className="modal-heading">
        <div><p className="eyebrow">New request</p><h2 id="create-ticket-title">Create a ticket</h2></div>
        <button className="icon-button" aria-label="Close create ticket dialog" onClick={close}>×</button>
      </div>
      {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
      {categories.isError && <ErrorBanner message={categories.error instanceof Error ? categories.error.message : 'Categories could not be loaded.'} />}
      <form className="form-grid" onSubmit={submit} noValidate>
        <label className="field field-wide">Title
          <input autoFocus maxLength={100} placeholder="What do you need help with?" {...form.register('title')} />
          {form.formState.errors.title && <small className="field-error">{form.formState.errors.title.message}</small>}
        </label>
        <label className="field">Category
          <select {...form.register('categoryId')} defaultValue="" disabled={categories.isLoading || categories.isError}>
            <option value="" disabled>{categories.isLoading ? 'Loading categories…' : 'Select a category'}</option>
            {categories.data?.filter((item) => item.active).map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}
          </select>
          {form.formState.errors.categoryId && <small className="field-error">{form.formState.errors.categoryId.message}</small>}
        </label>
        <label className="field">Priority
          <select {...form.register('priority')}>
            <option value="LOW">Low</option><option value="MEDIUM">Medium</option><option value="HIGH">High</option>
          </select>
        </label>
        <label className="field field-wide">Description
          <textarea rows={5} maxLength={2000} placeholder="Add details that will help the support team." {...form.register('description')} />
          {form.formState.errors.description && <small className="field-error">{form.formState.errors.description.message}</small>}
        </label>
        <div className="field field-wide attachment-note">
          <strong>Attachments</strong>
          <p>File uploads are not available in the current backend API.</p>
        </div>
        <div className="modal-actions field-wide">
          <button type="button" className="button button-secondary" onClick={close}>Cancel</button>
          <button className="button button-danger" disabled={form.formState.isSubmitting || categories.isLoading}>
            {form.formState.isSubmitting ? 'Creating…' : 'Create ticket'}
          </button>
        </div>
      </form>
    </section>
  </div>
}

import { useEffect, useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { LifeBuoy } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router-dom'
import { z } from 'zod'
import { ErrorBanner } from '../components/Shared'
import { ApiError, api } from '../lib/api/client'

const registrationSchema = z.object({
  password: z.string()
    .min(12, 'Use at least 12 characters.')
    .max(128, 'Use no more than 128 characters.'),
  confirmPassword: z.string(),
}).refine((value) => value.password === value.confirmPassword, {
  path: ['confirmPassword'],
  message: 'Enter the same password in both fields.',
})

type RegistrationValues = z.infer<typeof registrationSchema>

const roleLabels = {
  EMPLOYEE: 'Employee',
  SUPPORT: 'Support',
  ADMIN: 'Administrator',
} as const

export function RegisterPage() {
  const [token] = useState(() => new URLSearchParams(window.location.search).get('token') ?? '')
  const [completed, setCompleted] = useState(false)
  const invitation = useQuery({
    queryKey: ['invitation', token],
    queryFn: () => api.inspectInvitation(token),
    enabled: Boolean(token),
    retry: false,
  })
  const form = useForm<RegistrationValues>({
    resolver: zodResolver(registrationSchema),
    defaultValues: { password: '', confirmPassword: '' },
  })

  useEffect(() => {
    if (token) {
      window.history.replaceState(window.history.state, '', window.location.pathname)
    }
  }, [token])

  async function submit(values: RegistrationValues) {
    form.clearErrors('root')
    try {
      await api.acceptInvitation({ token, password: values.password })
      setCompleted(true)
    } catch (error) {
      form.setError('root', {
        message: error instanceof ApiError
          ? error.message
          : 'Your account could not be created. Ask your administrator to send a new invitation.',
      })
    }
  }

  return <main className="login-page">
    <section className="login-card">
      <div className="login-brand"><span className="brand-icon"><LifeBuoy size={22} /></span><div><strong>Kindred</strong><small>Support desk</small></div></div>
      <p className="eyebrow">Organization invitation</p>
      <h1>Set up your account.</h1>
      {!token
        ? <ErrorBanner message="A valid invitation link is required. Ask your workspace administrator to invite you." />
        : invitation.isLoading
          ? <p role="status" className="login-copy">Checking your invitation…</p>
          : invitation.isError
            ? <ErrorBanner message={invitation.error instanceof Error ? invitation.error.message : 'This invitation is invalid or expired. Ask your administrator to send a new one.'} />
            : invitation.data && (completed
              ? <>
                <p role="status" className="success-banner">Your account is created. Check your email and verify your address before signing in.</p>
                <p className="login-foot"><Link to="/login">Go to sign in</Link></p>
              </>
              : <>
                <p className="login-copy">Create a password for the invitation addressed to {invitation.data.email}.</p>
                <dl className="invitation-summary">
                  <div><dt>Name</dt><dd>{invitation.data.firstName} {invitation.data.lastName}</dd></div>
                  <div><dt>Department</dt><dd>{invitation.data.department}</dd></div>
                  <div><dt>Role</dt><dd>{roleLabels[invitation.data.role]}</dd></div>
                </dl>
                {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
                <form className="login-form" onSubmit={form.handleSubmit(submit)} noValidate>
                  <label className="field">Password
                    <input type="password" autoComplete="new-password" {...form.register('password')} />
                    <small className="muted">Use 12–128 characters.</small>
                    {form.formState.errors.password && <small className="field-error">{form.formState.errors.password.message}</small>}
                  </label>
                  <label className="field">Confirm password
                    <input type="password" autoComplete="new-password" {...form.register('confirmPassword')} />
                    {form.formState.errors.confirmPassword && <small className="field-error">{form.formState.errors.confirmPassword.message}</small>}
                  </label>
                  <button className="button button-danger login-submit" disabled={form.formState.isSubmitting}>
                    Create account
                  </button>
                </form>
              </>)}
      {!completed && <p className="login-foot"><Link to="/login">Back to sign in</Link></p>}
    </section>
  </main>
}
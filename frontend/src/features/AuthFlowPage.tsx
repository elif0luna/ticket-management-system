import { useEffect, useRef, useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { Link, useSearchParams } from 'react-router-dom'
import { z } from 'zod'
import { ApiError, api } from '../lib/api/client'
import { ErrorBanner } from '../components/Shared'

const requestSchema = z.object({
  email: z.string().trim().email('Enter a valid work email address.'),
})

const resetSchema = z.object({
  password: z.string().min(12, 'Use at least 12 characters.').max(128, 'Use no more than 128 characters.'),
  confirmPassword: z.string(),
}).refine((value) => value.password === value.confirmPassword, {
  path: ['confirmPassword'],
  message: 'Enter the same password in both fields.',
})

type RequestValues = z.infer<typeof requestSchema>
type ResetValues = z.infer<typeof resetSchema>

export function PasswordResetRequestPage() {
  const [submitted, setSubmitted] = useState(false)
  const form = useForm<RequestValues>({
    resolver: zodResolver(requestSchema),
    defaultValues: { email: '' },
  })

  async function submit(values: RequestValues) {
    form.clearErrors('root')
    try {
      await api.requestPasswordReset(values)
      setSubmitted(true)
    } catch (error) {
      form.setError('root', { message: error instanceof ApiError ? error.message : 'The request could not be completed. Try again.' })
    }
  }

  return <main className="login-page"><section className="login-card">
    <p className="eyebrow">Account recovery</p><h1>Reset your password.</h1>
    <p className="login-copy">Enter your work email. If an account exists, we’ll send a short-lived reset link.</p>
    {submitted && <p role="status" className="success-banner">If the account exists, password reset instructions have been sent.</p>}
    {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
    <form className="login-form" onSubmit={form.handleSubmit(submit)} noValidate>
      <label className="field">Work email<input type="email" autoComplete="email" {...form.register('email')} />
        {form.formState.errors.email && <small className="field-error">{form.formState.errors.email.message}</small>}
      </label>
      <button className="button button-danger login-submit" disabled={form.formState.isSubmitting}>Send reset link</button>
    </form>
    <p className="login-foot"><Link to="/login">Back to sign in</Link></p>
  </section></main>
}

export function EmailVerificationRequestPage() {
  const [submitted, setSubmitted] = useState(false)
  const form = useForm<RequestValues>({
    resolver: zodResolver(requestSchema),
    defaultValues: { email: '' },
  })

  async function submit(values: RequestValues) {
    form.clearErrors('root')
    try {
      await api.requestEmailVerification(values.email)
      setSubmitted(true)
    } catch (error) {
      form.setError('root', { message: error instanceof ApiError ? error.message : 'The request could not be completed. Try again.' })
    }
  }

  return <main className="login-page"><section className="login-card">
    <p className="eyebrow">Email verification</p><h1>Resend your verification link.</h1>
    <p className="login-copy">If your account needs verification, we’ll send a new link.</p>
    {submitted && <p role="status" className="success-banner">If the account requires verification, instructions have been sent.</p>}
    {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
    <form className="login-form" onSubmit={form.handleSubmit(submit)} noValidate>
      <label className="field">Work email<input type="email" autoComplete="email" {...form.register('email')} />
        {form.formState.errors.email && <small className="field-error">{form.formState.errors.email.message}</small>}
      </label>
      <button className="button button-danger login-submit" disabled={form.formState.isSubmitting}>Send verification link</button>
    </form>
    <p className="login-foot"><Link to="/login">Back to sign in</Link></p>
  </section></main>
}

export function PasswordResetCompletePage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const [completed, setCompleted] = useState(false)
  const form = useForm<ResetValues>({
    resolver: zodResolver(resetSchema),
    defaultValues: { password: '', confirmPassword: '' },
  })

  async function submit(values: ResetValues) {
    form.clearErrors('root')
    try {
      await api.completePasswordReset({ token, newPassword: values.password })
      setCompleted(true)
    } catch (error) {
      form.setError('root', { message: error instanceof ApiError ? error.message : 'The password could not be reset. Request a new link and try again.' })
    }
  }

  return <main className="login-page"><section className="login-card">
    <p className="eyebrow">Account recovery</p><h1>Choose a new password.</h1>
    {completed
      ? <><p role="status" className="success-banner">Password reset successfully. Other active sessions have been signed out.</p><p className="login-foot"><Link to="/login">Sign in</Link></p></>
      : <>
        {!token && <ErrorBanner message="This reset link is incomplete. Request a new password reset link." />}
        {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
        <form className="login-form" onSubmit={form.handleSubmit(submit)} noValidate>
          <label className="field">New password<input type="password" autoComplete="new-password" {...form.register('password')} />
            {form.formState.errors.password && <small className="field-error">{form.formState.errors.password.message}</small>}
          </label>
          <label className="field">Confirm password<input type="password" autoComplete="new-password" {...form.register('confirmPassword')} />
            {form.formState.errors.confirmPassword && <small className="field-error">{form.formState.errors.confirmPassword.message}</small>}
          </label>
          <button className="button button-danger login-submit" disabled={!token || form.formState.isSubmitting}>Reset password</button>
        </form>
      </>}
    <p className="login-foot"><Link to="/login">Back to sign in</Link></p>
  </section></main>
}

export function EmailVerificationPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const started = useRef(false)
  const [message, setMessage] = useState('Verifying your email…')
  const [error, setError] = useState('')

  useEffect(() => {
    if (started.current) return
    started.current = true
    if (!token) return
    void api.verifyEmail(token).then(() => {
      setMessage('Email verified successfully. You can now sign in.')
    }).catch((cause: unknown) => {
      setError(cause instanceof ApiError ? cause.message : 'Email verification failed. Ask your administrator to resend the link.')
    })
  }, [token])

  return <main className="login-page"><section className="login-card">
    <p className="eyebrow">Email verification</p><h1>Confirm your email.</h1>
    {!token ? <ErrorBanner message="This verification link is incomplete. Ask your administrator to resend it." />
      : error ? <ErrorBanner message={error} /> : <p role="status" className="success-banner">{message}</p>}
    <p className="login-foot"><Link to="/login">Go to sign in</Link></p>
  </section></main>
}

import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { Link, Navigate } from 'react-router-dom'
import { z } from 'zod'
import { LifeBuoy, ArrowRight } from 'lucide-react'
import { useAuth } from '../app/authContext'
import { ErrorBanner } from '../components/Shared'
import { ApiError } from '../lib/api/client'

const schema = z.object({
  email: z.string().trim().email('Enter a valid work email address.'),
  password: z.string().min(1, 'Enter your password.'),
})

type Credentials = z.infer<typeof schema>

export function LoginPage() {
  const { user, ready, signIn } = useAuth()
  const form = useForm<Credentials>({
    resolver: zodResolver(schema),
    defaultValues: { email: '', password: '' },
  })

  if (user) return <Navigate to="/dashboard" replace />
  if (!ready) return <main className="login-page"><p role="status">Restoring your session…</p></main>

  async function submit(credentials: Credentials) {
    form.clearErrors('root')
    try {
      await signIn(credentials)
    } catch (error) {
      form.setError('root', { message: error instanceof ApiError ? error.message : error instanceof Error ? error.message : 'Sign in failed. Check your details and try again.' })
    }
  }

  return <main className="login-page">
    <div className="login-decoration"><span className="login-spark spark-one">✳</span><span className="login-spark spark-two">✳</span><span className="login-spark spark-three">✳</span></div>
    <section className="login-card">
      <div className="login-brand"><span className="brand-icon"><LifeBuoy size={22} /></span><div><strong>Kindred</strong><small>Support desk</small></div></div>
      <p className="eyebrow">Welcome back</p><h1>Good support<br />starts here.</h1>
      <p className="login-copy">Sign in to pick up where you left off.</p>
      {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
      <form className="login-form" onSubmit={form.handleSubmit(submit)} noValidate>
        <label className="field">Work email
          <input type="email" autoComplete="username" placeholder="you@organization.com" {...form.register('email')} />
          {form.formState.errors.email && <small className="field-error">{form.formState.errors.email.message}</small>}
        </label>
        <label className="field">Password
          <input type="password" autoComplete="current-password" placeholder="Your password" {...form.register('password')} />
          {form.formState.errors.password && <small className="field-error">{form.formState.errors.password.message}</small>}
        </label>
        <button className="button button-danger login-submit" disabled={form.formState.isSubmitting}>Sign in <ArrowRight size={17} /></button>
      </form>
      <p className="login-foot"><Link to="/forgot-password">Forgot password?</Link> · <Link to="/request-verification">Resend verification email</Link><br />New to the workspace? Ask an administrator for an invitation.</p>
    </section>
    <footer>Kindred Support · A little care goes a long way.</footer>
  </main>
}

import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router-dom'
import { LifeBuoy } from 'lucide-react'
import { z } from 'zod'
import { ErrorBanner } from '../components/Shared'
import { ApiError, api } from '../lib/api/client'

const registrationSchema = z.object({
  firstName: z.string().trim().min(1, 'Enter your first name.').max(100, 'Keep your first name under 100 characters.'),
  lastName: z.string().trim().min(1, 'Enter your last name.').max(100, 'Keep your last name under 100 characters.'),
  email: z.string().trim().email('Enter a valid email address.').max(254, 'Keep your email under 254 characters.'),
  department: z.string().trim().min(1, 'Enter your department.').max(100, 'Keep your department under 100 characters.'),
  role: z.enum(['EMPLOYEE', 'SUPPORT']),
  password: z.string().min(12, 'Use at least 12 characters.').max(128, 'Use no more than 128 characters.'),
  confirmPassword: z.string(),
}).refine((value) => value.password === value.confirmPassword, {
  path: ['confirmPassword'],
  message: 'Enter the same password in both fields.',
})

type RegistrationValues = z.infer<typeof registrationSchema>

export function RegisterPage() {
  const [submittedRole, setSubmittedRole] = useState<RegistrationValues['role'] | null>(null)
  const form = useForm<RegistrationValues>({
    resolver: zodResolver(registrationSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      email: '',
      department: '',
      role: 'EMPLOYEE',
      password: '',
      confirmPassword: '',
    },
  })

  async function submit(values: RegistrationValues) {
    form.clearErrors('root')
    try {
      await api.register({
        firstName: values.firstName,
        lastName: values.lastName,
        email: values.email,
        department: values.department,
        role: values.role,
        password: values.password,
      })
      setSubmittedRole(values.role)
    } catch (error) {
      form.setError('root', {
        message: error instanceof ApiError
          ? error.message
          : 'Your account could not be created. Check your details and try again.',
      })
    }
  }

  return <main className="login-page">
    <section className="login-card">
      <div className="login-brand"><span className="brand-icon"><LifeBuoy size={22} /></span><div><strong>Kindred</strong><small>Support desk</small></div></div>
      <p className="eyebrow">Create your account</p>
      <h1>Join your workspace.</h1>
      {submittedRole
        ? <>
          <p role="status" className="success-banner">
            Registration successful. You can now sign in to view tickets and add comments.
            {submittedRole === 'SUPPORT' && ' Your Support role request will be reviewed by an administrator.'}
          </p>
          <p className="login-foot"><Link to="/login">Go to sign in</Link></p>
        </>
        : <>
          <p className="login-copy">Enter your details to create a support desk account.</p>
          {form.formState.errors.root?.message && <ErrorBanner message={form.formState.errors.root.message} />}
          <form className="login-form" onSubmit={form.handleSubmit(submit)} noValidate>
            <label className="field">First name
              <input autoComplete="given-name" maxLength={100} {...form.register('firstName')} />
              {form.formState.errors.firstName && <small className="field-error">{form.formState.errors.firstName.message}</small>}
            </label>
            <label className="field">Last name
              <input autoComplete="family-name" maxLength={100} {...form.register('lastName')} />
              {form.formState.errors.lastName && <small className="field-error">{form.formState.errors.lastName.message}</small>}
            </label>
            <label className="field">Work email
              <input type="email" autoComplete="email" maxLength={254} {...form.register('email')} />
              {form.formState.errors.email && <small className="field-error">{form.formState.errors.email.message}</small>}
            </label>
            <label className="field">Department
              <input autoComplete="organization-title" maxLength={100} {...form.register('department')} />
              {form.formState.errors.department && <small className="field-error">{form.formState.errors.department.message}</small>}
            </label>
            <label className="field">Requested role
              <select {...form.register('role')}>
                <option value="EMPLOYEE">Employee</option>
                <option value="SUPPORT">Support (requires administrator approval)</option>
              </select>
              <small className="muted">Administrator access is only assigned by an existing administrator.</small>
            </label>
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
          <p className="login-foot">Already have an account? <Link to="/login">Sign in</Link></p>
        </>}
    </section>
  </main>
}

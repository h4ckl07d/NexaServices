import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { AuthFrame } from './AuthFrame'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { useNotifications } from '../../providers/notification-context'
import { getApiErrorMessage } from '../../providers/auth-context'
import { requestPasswordReset } from '../../services/auth'

export function ForgotPasswordPage() {
  const { notify } = useNotifications()
  const [submitted, setSubmitted] = useState(false)
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<{ email: string }>()
  const onSubmit = handleSubmit(async (values) => {
    try {
      await requestPasswordReset(values)
      setSubmitted(true)
    } catch (error) {
      notify(getApiErrorMessage(error), 'error')
    }
  })

  return <AuthFrame eyebrow="Account recovery" title="Reset your password" description="Enter the email address associated with your account.">
    {submitted ? <div className="form-success" role="status"><span className="form-success__icon">✓</span>
      <h3>Check your inbox</h3><p>If an account matches that address, password reset instructions will be sent.</p>
      <Link className="button button--secondary button--full" to="/login">Return to sign in</Link>
    </div> : <form className="auth-form" onSubmit={onSubmit} noValidate>
      <TextField label="Email address" type="email" autoComplete="email" placeholder="you@company.com"
        {...register('email', { required: 'Enter your email address', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email address' } })}
        error={errors.email?.message} />
      <Button type="submit" fullWidth loading={isSubmitting}>Send reset instructions</Button>
      <p className="auth-switch"><Link to="/login">Back to sign in</Link></p>
    </form>}
  </AuthFrame>
}

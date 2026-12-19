import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router'
import { AuthFrame } from './AuthFrame'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { useAuth, getApiErrorMessage } from '../../providers/auth-context'
import { useNotifications } from '../../providers/notification-context'
import type { RegisterRequest } from '../../types/auth'
import { getWorkspacePath } from '../../utils/workspace'

export function RegisterPage() {
  const { register: createAccount } = useAuth()
  const { notify } = useNotifications()
  const navigate = useNavigate()
  const { register: bindField, handleSubmit, formState: { errors, isSubmitting } } = useForm<RegisterRequest>()

  const onSubmit = handleSubmit(async (values) => {
    try {
      const user = await createAccount(values)
      navigate(getWorkspacePath(user.roles), { replace: true })
    } catch (error) {
      notify(getApiErrorMessage(error), 'error')
    }
  })

  return <AuthFrame eyebrow="Get started" title="Create your account" description="Set up your secure business services workspace.">
    <form className="auth-form" onSubmit={onSubmit} noValidate>
      <div className="field-grid"><TextField label="First name" autoComplete="given-name" placeholder="First name"
        {...bindField('firstName', { required: 'Enter your first name', maxLength: { value: 100, message: 'Use 100 characters or fewer' } })}
        error={errors.firstName?.message} />
        <TextField label="Last name" autoComplete="family-name" placeholder="Last name"
          {...bindField('lastName', { required: 'Enter your last name', maxLength: { value: 100, message: 'Use 100 characters or fewer' } })}
          error={errors.lastName?.message} /></div>
      <TextField label="Work email" type="email" autoComplete="email" placeholder="you@company.com"
        {...bindField('email', { required: 'Enter your email address', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email address' } })}
        error={errors.email?.message} />
      <TextField label="Phone number" type="tel" autoComplete="tel" placeholder="Optional"
        {...bindField('phone', { maxLength: { value: 50, message: 'Use 50 characters or fewer' } })} error={errors.phone?.message} />
      <TextField label="Password" type="password" autoComplete="new-password" placeholder="At least 12 characters"
        {...bindField('password', { required: 'Create a password', minLength: { value: 12, message: 'Use at least 12 characters' }, maxLength: { value: 72, message: 'Use 72 characters or fewer' } })}
        error={errors.password?.message} hint="Use 12 or more characters for your password." />
      <Button type="submit" fullWidth loading={isSubmitting}>Create account</Button>
      <p className="auth-switch">Already have an account? <Link to="/login">Sign in</Link></p>
      <p className="auth-legal">By creating an account, you agree to use this workspace responsibly.</p>
    </form>
  </AuthFrame>
}

import { useForm } from 'react-hook-form'
import { Link, useLocation, useNavigate } from 'react-router'
import { AuthFrame } from './AuthFrame'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { useAuth, getApiErrorMessage } from '../../providers/auth-context'
import { useNotifications } from '../../providers/notification-context'
import type { LoginRequest } from '../../types/auth'
import { getWorkspacePath } from '../../utils/workspace'

export function LoginPage() {
  const { login } = useAuth()
  const { notify } = useNotifications()
  const navigate = useNavigate()
  const location = useLocation()
  const { register: bindField, handleSubmit, formState: { errors, isSubmitting } } = useForm<LoginRequest>()

  const onSubmit = handleSubmit(async (values) => {
    try {
      const user = await login(values)
      const returnTo = (location.state as { from?: string } | null)?.from
      navigate(returnTo?.startsWith('/') ? returnTo : getWorkspacePath(user.roles), { replace: true })
    } catch (error) {
      notify(getApiErrorMessage(error), 'error')
    }
  })

  return <AuthFrame eyebrow="Welcome back" title="Sign in to your account" description="Enter your details to continue to your workspace.">
    <form className="auth-form" onSubmit={onSubmit} noValidate>
      <TextField label="Email address" type="email" autoComplete="email" placeholder="you@company.com"
        {...bindField('email', { required: 'Enter your email address', pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a valid email address' } })}
        error={errors.email?.message} />
      <div className="field-with-link"><Link to="/forgot-password">Forgot password?</Link>
        <TextField label="Password" type="password" autoComplete="current-password" placeholder="Enter your password"
          {...bindField('password', { required: 'Enter your password' })} error={errors.password?.message} />
      </div>
      <Button type="submit" fullWidth loading={isSubmitting}>Sign in</Button>
      <p className="auth-switch">New to Nexa Services? <Link to="/register">Create an account</Link></p>
    </form>
  </AuthFrame>
}

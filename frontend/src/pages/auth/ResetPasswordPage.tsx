import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useSearchParams } from 'react-router'
import { AuthFrame } from './AuthFrame'
import { Button } from '../../components/forms/Button'
import { TextField } from '../../components/forms/TextField'
import { useNotifications } from '../../providers/notification-context'
import { getApiErrorMessage } from '../../providers/auth-context'
import { confirmPasswordReset } from '../../services/auth'

interface ResetForm { newPassword: string; confirmPassword: string }

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const [complete, setComplete] = useState(false)
  const { notify } = useNotifications()
  const { register, handleSubmit, watch, formState: { errors, isSubmitting } } = useForm<ResetForm>()
  const token = searchParams.get('token') ?? ''
  const onSubmit = handleSubmit(async ({ newPassword }) => {
    if (!token) {
      notify('This reset link is missing its token. Request a new link to continue.', 'error')
      return
    }
    try {
      await confirmPasswordReset({ token, newPassword })
      setComplete(true)
    } catch (error) {
      notify(getApiErrorMessage(error), 'error')
    }
  })

  return <AuthFrame eyebrow="Account recovery" title="Choose a new password" description="Create a new password to secure your account.">
    {complete ? <div className="form-success" role="status"><span className="form-success__icon">✓</span>
      <h3>Password updated</h3><p>Your password has been changed. You can now sign in with the new password.</p>
      <Link className="button button--primary button--full" to="/login">Continue to sign in</Link>
    </div> : <form className="auth-form" onSubmit={onSubmit} noValidate>
      <TextField label="New password" type="password" autoComplete="new-password" placeholder="At least 12 characters"
        {...register('newPassword', { required: 'Enter a new password', minLength: { value: 12, message: 'Use at least 12 characters' }, maxLength: { value: 72, message: 'Use 72 characters or fewer' } })}
        error={errors.newPassword?.message} />
      <TextField label="Confirm new password" type="password" autoComplete="new-password" placeholder="Re-enter your password"
        {...register('confirmPassword', { required: 'Confirm your new password', validate: (value) => value === watch('newPassword') || 'Passwords do not match' })}
        error={errors.confirmPassword?.message} />
      <Button type="submit" fullWidth loading={isSubmitting}>Update password</Button>
      <p className="auth-switch"><Link to="/forgot-password">Request another reset link</Link></p>
    </form>}
  </AuthFrame>
}

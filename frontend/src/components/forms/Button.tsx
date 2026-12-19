import type { ButtonHTMLAttributes, PropsWithChildren } from 'react'
import { LoaderCircle } from 'lucide-react'

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger'
interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant
  loading?: boolean
  fullWidth?: boolean
}

export function Button({ children, variant = 'primary', loading = false, fullWidth = false,
  className = '', disabled, ...props }: PropsWithChildren<ButtonProps>) {
  const classes = ['button', `button--${variant}`, fullWidth ? 'button--full' : '', className]
    .filter(Boolean).join(' ')
  return (
    <button {...props} className={classes} disabled={disabled || loading}>
      {loading && <LoaderCircle size={16} className="button__spinner" aria-hidden="true" />}
      {children}
    </button>
  )
}

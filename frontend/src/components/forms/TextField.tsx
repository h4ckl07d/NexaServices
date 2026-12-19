import { useId, type InputHTMLAttributes } from 'react'

interface TextFieldProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string
  error?: string
  hint?: string
}

export function TextField({ label, error, hint, id, className = '', ...props }: TextFieldProps) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const hintId = `${inputId}-hint`
  const errorId = `${inputId}-error`
  return (
    <div className="field">
      <label className="field__label" htmlFor={inputId}>{label}</label>
      <input {...props} id={inputId} className={`field__input ${error ? 'field__input--error' : ''} ${className}`.trim()}
        aria-invalid={Boolean(error)} aria-describedby={error ? errorId : hint ? hintId : undefined} />
      {hint && !error && <span className="field__hint" id={hintId}>{hint}</span>}
      {error && <span className="field__error" id={errorId}>{error}</span>}
    </div>
  )
}

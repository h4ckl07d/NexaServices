import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { Button } from './Button'

describe('Button', () => {
  it('renders its label and forwards click events', () => {
    const onClick = vi.fn()
    render(<Button onClick={onClick}>Save changes</Button>)
    fireEvent.click(screen.getByRole('button', { name: 'Save changes' }))
    expect(onClick).toHaveBeenCalledOnce()
  })

  it('disables itself while showing a loading state', () => {
    render(<Button loading>Continue</Button>)
    expect(screen.getByRole('button', { name: 'Continue' })).toBeDisabled()
  })
})

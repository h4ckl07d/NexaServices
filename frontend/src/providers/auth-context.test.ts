import { AxiosError } from 'axios'
import { describe, expect, it } from 'vitest'
import { getApiErrorMessage, isForbidden, isUnauthorized } from './auth-context'

function apiError(status: number, message = 'Backend message') {
  return { isAxiosError: true, response: { status, data: { message } } } as unknown as AxiosError
}

describe('API error handling', () => {
  it('describes a 401 as an expired session', () => {
    const error = apiError(401)

    expect(getApiErrorMessage(error)).toBe('Your session has expired. Please sign in again.')
    expect(isUnauthorized(error)).toBe(true)
    expect(isForbidden(error)).toBe(false)
  })

  it('describes a 403 as missing permission', () => {
    const error = apiError(403)

    expect(getApiErrorMessage(error)).toBe('You do not have permission to perform this action.')
    expect(isForbidden(error)).toBe(true)
  })

  it('uses backend messages for other failures', () => {
    expect(getApiErrorMessage(apiError(422))).toBe('Backend message')
  })
})

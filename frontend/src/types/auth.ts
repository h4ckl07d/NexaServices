export type UserRole = 'CUSTOMER' | 'SUPPORT_AGENT' | 'ADMIN'

export interface UserProfile {
  id: string
  email: string
  firstName: string
  lastName: string
  phone: string | null
  roles: UserRole[]
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest extends LoginRequest {
  firstName: string
  lastName: string
  phone?: string
}

export interface PasswordResetRequest {
  email: string
}

export interface PasswordResetConfirmRequest {
  token: string
  newPassword: string
}

export interface ApiErrorResponse {
  status: number
  error: string
  message: string
  timestamp: string
}

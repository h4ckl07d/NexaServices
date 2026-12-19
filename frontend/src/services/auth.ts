import axios from 'axios'
import api from './axios'
import type {
  LoginRequest,
  PasswordResetConfirmRequest,
  PasswordResetRequest,
  RegisterRequest,
  UserProfile,
} from '../types/auth'

export async function getCurrentUser(): Promise<UserProfile | null> {
  await api.get('/health')
  try {
    const response = await api.get<UserProfile>('/users/me')
    return response.data
  } catch (error) {
    if (axios.isAxiosError(error) && error.response?.status === 401) return null
    throw error
  }
}

export async function login(credentials: LoginRequest): Promise<UserProfile> {
  const response = await api.post<UserProfile>('/auth/login', credentials)
  return response.data
}

export async function register(details: RegisterRequest): Promise<UserProfile> {
  const response = await api.post<UserProfile>('/auth/register', details)
  return response.data
}

export async function logout(): Promise<void> {
  await api.post('/auth/logout')
}

export async function requestPasswordReset(request: PasswordResetRequest): Promise<void> {
  await api.post('/auth/password-reset/request', request)
}

export async function confirmPasswordReset(request: PasswordResetConfirmRequest): Promise<void> {
  await api.post('/auth/password-reset/confirm', request)
}

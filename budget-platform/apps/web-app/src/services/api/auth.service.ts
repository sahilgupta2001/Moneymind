import { get, post } from './client'

export interface UserInfo {
  id: number
  email: string
  name: string
  role: string
  baseCurrency: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: UserInfo
}

export interface RegisterPayload {
  name: string
  email: string
  password: string
}

export interface LoginPayload {
  email: string
  password: string
  // Only sent once the account is known to require 2FA; accepts a TOTP code or a backup code.
  totpCode?: string
}

export interface TwoFactorStatus {
  enabled: boolean
  remainingBackupCodes: number
}

export interface TwoFactorSetup {
  secret: string
  otpauthUri: string
}

export interface TwoFactorBackupCodes {
  backupCodes: string[]
}

export interface ForgotPasswordResponse {
  message: string
  // Dev-only: present when the server exposes the token (no email service configured).
  resetToken: string | null
}

/** Error message the login endpoint returns when the password is correct but a 2FA code is needed. */
export const TWO_FACTOR_REQUIRED = 'Two-factor authentication code required'

export const authService = {
  register: (payload: RegisterPayload) =>
    post<AuthResponse>('/auth/register', payload),

  login: (payload: LoginPayload) =>
    post<AuthResponse>('/auth/login', payload),

  googleAuth: (credential: string) =>
    post<AuthResponse>('/auth/google', { credential }),

  forgotPassword: (email: string) =>
    post<ForgotPasswordResponse>('/auth/forgot-password', { email }),

  resetPassword: (token: string, newPassword: string) =>
    post<void>('/auth/reset-password', { token, newPassword }),

  refresh: (refreshToken: string) =>
    post<AuthResponse>('/auth/refresh', { refreshToken }),

  logout: () =>
    post<void>('/auth/logout'),

  me: () =>
    post<UserInfo>('/auth/me'),

  twoFactorStatus: () =>
    get<TwoFactorStatus>('/auth/2fa/status'),

  setupTwoFactor: () =>
    post<TwoFactorSetup>('/auth/2fa/setup'),

  enableTwoFactor: (code: string) =>
    post<TwoFactorBackupCodes>('/auth/2fa/enable', { code }),

  regenerateBackupCodes: (code: string) =>
    post<TwoFactorBackupCodes>('/auth/2fa/backup-codes', { code }),

  disableTwoFactor: (code: string) =>
    post<void>('/auth/2fa/disable', { code }),
}

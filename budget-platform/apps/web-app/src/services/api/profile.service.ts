import { patch, put } from './client'
import { UserInfo } from './auth.service'

export interface ProfilePayload {
  name: string
  email: string
  baseCurrency: string
}

export interface PasswordChangePayload {
  currentPassword: string
  newPassword: string
}

export const profileService = {
  update: (payload: ProfilePayload) => patch<UserInfo>('/profile', payload),
  changePassword: (payload: PasswordChangePayload) => put<void>('/profile/password', payload),
}

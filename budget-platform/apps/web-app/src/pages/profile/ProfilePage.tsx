import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { useAuth } from '@/context/AuthContext'
import { profileService } from '@/services/api/profile.service'
import { CURRENCIES } from '@/services/api/currency.service'
import { TwoFactorSettings } from '@/components/settings/TwoFactorSettings'
import { SmartImportSettings } from '@/components/settings/SmartImportSettings'

export function ProfilePage() {
  const { user, updateUser, logout } = useAuth()
  const navigate = useNavigate()

  const [name, setName] = useState(user?.name ?? '')
  const [email, setEmail] = useState(user?.email ?? '')
  const [baseCurrency, setBaseCurrency] = useState(user?.baseCurrency ?? 'USD')
  const [profileSaving, setProfileSaving] = useState(false)
  const [profileError, setProfileError] = useState<string | null>(null)
  const [profileSuccess, setProfileSuccess] = useState(false)

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [pwSaving, setPwSaving] = useState(false)
  const [pwError, setPwError] = useState<string | null>(null)
  const [pwSuccess, setPwSuccess] = useState(false)

  const handleProfileSave = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!name.trim() || !email.trim()) {
      setProfileError('Name and email are required.')
      return
    }
    const emailChanged = email.trim().toLowerCase() !== (user?.email ?? '').toLowerCase()
    setProfileSaving(true)
    setProfileError(null)
    setProfileSuccess(false)
    try {
      const updated = await profileService.update({ name: name.trim(), email: email.trim(), baseCurrency })
      if (emailChanged) {
        // Token was invalidated server-side — log out and redirect with a clear message
        await logout()
        navigate('/login?reason=email_changed', { replace: true })
        return
      }
      updateUser(updated)
      setProfileSuccess(true)
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to update profile.'
      setProfileError(message)
    } finally {
      setProfileSaving(false)
    }
  }

  const handlePasswordChange = async (e: React.FormEvent) => {
    e.preventDefault()
    if (newPassword !== confirmPassword) {
      setPwError('New passwords do not match.')
      return
    }
    if (newPassword.length < 8) {
      setPwError('New password must be at least 8 characters.')
      return
    }
    setPwSaving(true)
    setPwError(null)
    setPwSuccess(false)
    try {
      await profileService.changePassword({ currentPassword, newPassword })
      setPwSuccess(true)
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
      // Token is invalidated on password change — force logout
      setTimeout(async () => {
        await logout()
        navigate('/login', { replace: true })
      }, 1500)
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to change password.'
      setPwError(message)
    } finally {
      setPwSaving(false)
    }
  }

  return (
    <div className="space-y-6 max-w-xl">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Settings</h1>
        <p className="mt-1 text-sm text-primary-500">Manage your profile and account security.</p>
      </div>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Profile</h2>
        <form onSubmit={handleProfileSave} className="space-y-4">
          <Input
            id="profile-name"
            label="Name"
            value={name}
            onChange={(e) => { setName(e.target.value); setProfileSuccess(false) }}
            required
          />
          <Input
            id="profile-email"
            label="Email"
            type="email"
            value={email}
            onChange={(e) => { setEmail(e.target.value); setProfileSuccess(false) }}
            required
          />
          <div className="flex flex-col gap-1">
            <label htmlFor="base-currency" className="text-sm font-medium text-primary-700">
              Base Currency
            </label>
            <select
              id="base-currency"
              value={baseCurrency}
              onChange={(e) => { setBaseCurrency(e.target.value); setProfileSuccess(false) }}
              className="rounded-lg border border-white/70 px-3 py-2 text-sm text-primary-900 shadow-sm focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500"
            >
              {CURRENCIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
            <p className="text-xs text-primary-400">
              Net worth, analytics, and reports are converted into this currency.
            </p>
          </div>
          {profileError && <p className="text-sm text-negative-600">{profileError}</p>}
          {profileSuccess && <p className="text-sm text-positive-600">Profile updated.</p>}
          <div className="flex justify-end">
            <Button type="submit" loading={profileSaving}>Save Profile</Button>
          </div>
        </form>
      </Card>

      <Card>
        <h2 className="mb-1 text-base font-semibold text-primary-700">Change Password</h2>
        <p className="mb-4 text-xs text-primary-400">You will be signed out after changing your password.</p>
        <form onSubmit={handlePasswordChange} className="space-y-4">
          <Input
            id="current-password"
            label="Current Password"
            type="password"
            value={currentPassword}
            onChange={(e) => { setCurrentPassword(e.target.value); setPwSuccess(false) }}
            required
          />
          <Input
            id="new-password"
            label="New Password"
            type="password"
            value={newPassword}
            onChange={(e) => { setNewPassword(e.target.value); setPwSuccess(false) }}
            required
          />
          <Input
            id="confirm-password"
            label="Confirm New Password"
            type="password"
            value={confirmPassword}
            onChange={(e) => { setConfirmPassword(e.target.value); setPwSuccess(false) }}
            required
          />
          {pwError && <p className="text-sm text-negative-600">{pwError}</p>}
          {pwSuccess && <p className="text-sm text-positive-600">Password changed. Signing you out…</p>}
          <div className="flex justify-end">
            <Button type="submit" loading={pwSaving}>Change Password</Button>
          </div>
        </form>
      </Card>

      <TwoFactorSettings />

      <SmartImportSettings />
    </div>
  )
}

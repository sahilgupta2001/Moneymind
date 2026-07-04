import { useState, FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { Card } from '@/components/ui/Card'
import { authService } from '@/services/api/auth.service'

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const token = searchParams.get('token') ?? ''

  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [done, setDone] = useState(false)
  const [error, setError] = useState('')

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError('')
    if (password.length < 8) {
      setError('Password must be at least 8 characters.')
      return
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    setLoading(true)
    try {
      await authService.resetPassword(token, password)
      setDone(true)
      // Send them to login after a short beat so they see the success state.
      setTimeout(() => navigate('/login', { replace: true }), 1800)
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
      setError(msg ?? 'This reset link is invalid or has expired. Please request a new one.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <Card className="glass-strong relative overflow-hidden">
      <div
        className="absolute inset-x-0 top-0 h-px"
        style={{ background: 'linear-gradient(90deg, transparent, rgba(200,160,74,0.8), transparent)' }}
      />
      <h2 className="text-center text-2xl font-semibold text-primary-900">Set a new password</h2>
      <div className="mx-auto my-2 h-0.5 w-12 rounded-full bg-gradient-to-r from-transparent via-gold-400 to-transparent" />
      <p className="mb-6 text-center text-sm text-primary-500">Choose a strong password you'll remember.</p>

      {!token ? (
        <p className="rounded-lg bg-negative-50 px-3 py-2 text-sm text-negative-700">
          Missing reset token. Please use the link from your reset email.
        </p>
      ) : done ? (
        <div className="animate-fade-up flex flex-col items-center gap-3 rounded-xl bg-positive-50 px-4 py-6 text-center">
          <span className="flex h-12 w-12 items-center justify-center rounded-full bg-positive-500/15 text-positive-600">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
              <path d="M20 6 9 17l-5-5" />
            </svg>
          </span>
          <p className="text-sm text-positive-700">Password updated! Redirecting you to sign in…</p>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <p className="rounded-lg bg-negative-50 px-3 py-2 text-sm text-negative-700">{error}</p>
          )}
          <Input
            id="password"
            type="password"
            label="New password"
            placeholder="••••••••"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            autoComplete="new-password"
            autoFocus
          />
          <Input
            id="confirmPassword"
            type="password"
            label="Confirm new password"
            placeholder="••••••••"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            required
            autoComplete="new-password"
          />
          <Button type="submit" className="w-full" loading={loading}>
            {loading ? 'Updating…' : 'Reset password'}
          </Button>
        </form>
      )}

      <p className="mt-4 text-center text-sm text-primary-500">
        <Link to="/login" className="font-semibold text-primary-700 hover:text-gold-600 hover:underline">
          Back to sign in
        </Link>
      </p>
    </Card>
  )
}

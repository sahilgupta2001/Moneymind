import { useState, FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { Card } from '@/components/ui/Card'
import { authService } from '@/services/api/auth.service'

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(false)
  const [sent, setSent] = useState(false)
  const [message, setMessage] = useState('')
  const [devToken, setDevToken] = useState<string | null>(null)
  const [error, setError] = useState('')

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const res = await authService.forgotPassword(email)
      setMessage(res.message)
      setDevToken(res.resetToken)
      setSent(true)
    } catch {
      setError('Something went wrong. Please try again.')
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
      <h2 className="text-center text-2xl font-semibold text-primary-900">Forgot password?</h2>
      <div className="mx-auto my-2 h-0.5 w-12 rounded-full bg-gradient-to-r from-transparent via-gold-400 to-transparent" />
      <p className="mb-6 text-center text-sm text-primary-500">
        Enter your email and we'll send you a link to reset it.
      </p>

      {sent ? (
        <div className="animate-fade-up space-y-4">
          <div className="flex flex-col items-center gap-3 rounded-xl bg-positive-50 px-4 py-6 text-center">
            <span className="flex h-12 w-12 items-center justify-center rounded-full bg-positive-500/15 text-positive-600">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round" strokeLinejoin="round" className="h-6 w-6">
                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" /><path d="m22 4-10 10.01-3-3" />
              </svg>
            </span>
            <p className="text-sm text-positive-700">{message}</p>
          </div>

          {devToken && (
            <div className="rounded-xl border border-gold-200 bg-gold-50 px-4 py-3 text-sm">
              <p className="mb-2 font-medium text-gold-700">Dev mode — no email configured</p>
              <p className="mb-2 text-xs text-gold-700/80">
                Use this link to reset your password:
              </p>
              <Link
                to={`/reset-password?token=${encodeURIComponent(devToken)}`}
                className="break-all font-semibold text-primary-700 underline underline-offset-2 hover:text-gold-600"
              >
                Open reset link
              </Link>
            </div>
          )}
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <p className="rounded-lg bg-negative-50 px-3 py-2 text-sm text-negative-700">{error}</p>
          )}
          <Input
            id="email"
            type="email"
            label="Email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            autoComplete="email"
            autoFocus
          />
          <Button type="submit" className="w-full" loading={loading}>
            {loading ? 'Sending…' : 'Send reset link'}
          </Button>
        </form>
      )}

      <p className="mt-4 text-center text-sm text-primary-500">
        Remember your password?{' '}
        <Link to="/login" className="font-semibold text-primary-700 hover:text-gold-600 hover:underline">
          Back to sign in
        </Link>
      </p>
    </Card>
  )
}

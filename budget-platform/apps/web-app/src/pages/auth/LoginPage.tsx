import { useState, FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { Card } from '@/components/ui/Card'
import { GoogleButton } from '@/components/ui/GoogleButton'
import { useAuth } from '@/context/AuthContext'
import { TWO_FACTOR_REQUIRED } from '@/services/api/auth.service'

function errorMessage(err: unknown): string | undefined {
  return (err as { response?: { data?: { message?: string } } })?.response?.data?.message
}

export function LoginPage() {
  const { login, googleLogin } = useAuth()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [totpCode, setTotpCode] = useState('')
  const [needsTwoFactor, setNeedsTwoFactor] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const reason = searchParams.get('reason')

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      await login({ email, password, totpCode: needsTwoFactor ? totpCode : undefined })
      navigate('/dashboard', { replace: true })
    } catch (err) {
      const message = errorMessage(err)
      if (message === TWO_FACTOR_REQUIRED) {
        setNeedsTwoFactor(true)
      } else if (needsTwoFactor) {
        setError('Invalid code. Enter the current code from your authenticator app, or a backup code.')
      } else {
        setError('Invalid email or password.')
      }
    } finally {
      setLoading(false)
    }
  }

  const handleGoogleSuccess = async (credential: string) => {
    setError('')
    await googleLogin(credential)
    navigate('/dashboard', { replace: true })
  }

  return (
    <Card className="glass-strong relative overflow-hidden">
      {/* Shimmering gold top edge */}
      <div
        className="absolute inset-x-0 top-0 h-px"
        style={{
          background: 'linear-gradient(90deg, transparent, rgba(200,160,74,0.8), transparent)',
          backgroundSize: '200% 100%',
        }}
      />
      <h2 className="text-center text-2xl font-semibold text-primary-900">Welcome back</h2>
      <div className="mx-auto my-2 h-0.5 w-12 rounded-full bg-gradient-to-r from-transparent via-gold-400 to-transparent" />
      <p className="mb-6 text-center text-sm text-primary-500">Sign in to continue to your dashboard</p>

      {!needsTwoFactor && (
        <>
          <GoogleButton
            onSuccess={handleGoogleSuccess}
            onError={setError}
          />
          <div className="my-5 flex items-center gap-3">
            <div className="h-px flex-1 bg-primary-200/60" />
            <span className="text-xs font-medium text-primary-400">or continue with email</span>
            <div className="h-px flex-1 bg-primary-200/60" />
          </div>
        </>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        {reason === 'email_changed' && (
          <p className="rounded-lg bg-primary-50 px-3 py-2 text-sm text-primary-700">
            Your email was updated. Please sign in with your new address.
          </p>
        )}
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
          disabled={needsTwoFactor}
        />
        <div>
          <Input
            id="password"
            type="password"
            label="Password"
            placeholder="••••••••"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            autoComplete="current-password"
            disabled={needsTwoFactor}
          />
          {!needsTwoFactor && (
            <div className="mt-1.5 text-right">
              <Link
                to="/forgot-password"
                className="text-xs font-medium text-primary-500 transition-colors hover:text-gold-600 hover:underline"
              >
                Forgot password?
              </Link>
            </div>
          )}
        </div>
        {needsTwoFactor && (
          <div>
            <Input
              id="totp"
              type="text"
              label="Authentication code"
              placeholder="123456"
              value={totpCode}
              onChange={(e) => setTotpCode(e.target.value)}
              required
              autoFocus
              autoComplete="one-time-code"
              inputMode="numeric"
            />
            <p className="mt-1 text-xs text-primary-400">
              Enter the 6-digit code from your authenticator app, or one of your backup codes.
            </p>
          </div>
        )}
        <Button type="submit" className="w-full" loading={loading}>
          {loading ? 'Signing in…' : needsTwoFactor ? 'Verify code' : 'Sign in'}
        </Button>
      </form>
      <p className="mt-4 text-center text-sm text-primary-500">
        Don't have an account?{' '}
        <Link to="/register" className="font-semibold text-primary-700 hover:text-gold-600 hover:underline">
          Create one
        </Link>
      </p>
    </Card>
  )
}

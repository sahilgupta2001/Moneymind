import { useState, FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { Card } from '@/components/ui/Card'
import { GoogleButton } from '@/components/ui/GoogleButton'
import { useAuth } from '@/context/AuthContext'

export function RegisterPage() {
  const { register, googleLogin } = useAuth()
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError('')
    if (password !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    setLoading(true)
    try {
      await register({ name, email, password })
      navigate('/dashboard', { replace: true })
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
      setError(msg ?? 'Registration failed. Please try again.')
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
    <Card className="glass-strong">
      <h2 className="mb-1 text-center text-2xl font-semibold text-primary-900">Create your account</h2>
      <p className="mb-6 text-center text-sm text-primary-500">Start managing your money in minutes</p>

      {(
        <>
          <GoogleButton
            label="Sign up with Google"
            onSuccess={handleGoogleSuccess}
            onError={setError}
          />
          <div className="my-5 flex items-center gap-3">
            <div className="h-px flex-1 bg-primary-200/60" />
            <span className="text-xs font-medium text-primary-400">or sign up with email</span>
            <div className="h-px flex-1 bg-primary-200/60" />
          </div>
        </>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        {error && (
          <p className="rounded-lg bg-negative-50 px-3 py-2 text-sm text-negative-700">{error}</p>
        )}
        <Input
          id="name"
          type="text"
          label="Full name"
          placeholder="Jane Doe"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
          autoComplete="name"
        />
        <Input
          id="email"
          type="email"
          label="Email"
          placeholder="you@example.com"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
          autoComplete="email"
        />
        <Input
          id="password"
          type="password"
          label="Password"
          placeholder="••••••••"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
          autoComplete="new-password"
        />
        <Input
          id="confirmPassword"
          type="password"
          label="Confirm password"
          placeholder="••••••••"
          value={confirmPassword}
          onChange={(e) => setConfirmPassword(e.target.value)}
          required
          autoComplete="new-password"
        />
        <Button type="submit" className="w-full" loading={loading}>
          {loading ? 'Creating account…' : 'Create account'}
        </Button>
      </form>
      <p className="mt-4 text-center text-sm text-primary-500">
        Already have an account?{' '}
        <Link to="/login" className="font-semibold text-primary-700 hover:text-gold-600 hover:underline">
          Sign in
        </Link>
      </p>
    </Card>
  )
}

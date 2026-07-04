import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { authService, TwoFactorSetup, TwoFactorStatus } from '@/services/api/auth.service'

function readError(err: unknown, fallback: string): string {
  return (
    (err as { response?: { data?: { message?: string } } })?.response?.data?.message ?? fallback
  )
}

/** A "save these now" panel shown once after enabling 2FA or regenerating codes. */
function BackupCodesPanel({ codes, onDone }: { codes: string[]; onDone: () => void }) {
  const download = () => {
    const blob = new Blob([codes.join('\n') + '\n'], { type: 'text/plain' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'moneymind-backup-codes.txt'
    a.click()
    URL.revokeObjectURL(url)
  }

  return (
    <div className="rounded-xl border border-gold-300 bg-gold-50 p-4">
      <h3 className="text-sm font-semibold text-primary-800">Save your backup codes</h3>
      <p className="mt-1 text-xs text-primary-500">
        Each code works once if you lose your authenticator. They won't be shown again — store
        them somewhere safe.
      </p>
      <div className="my-3 grid grid-cols-2 gap-2 font-mono text-sm text-primary-900">
        {codes.map((c) => (
          <span key={c} className="rounded bg-white/80 px-2 py-1 text-center tracking-wider">{c}</span>
        ))}
      </div>
      <div className="flex gap-2">
        <Button type="button" variant="secondary" onClick={download}>Download</Button>
        <Button type="button" variant="secondary" onClick={() => navigator.clipboard?.writeText(codes.join('\n'))}>
          Copy
        </Button>
        <Button type="button" onClick={onDone}>I've saved them</Button>
      </div>
    </div>
  )
}

export function TwoFactorSettings() {
  const [status, setStatus] = useState<TwoFactorStatus | null>(null)
  const [setup, setSetup] = useState<TwoFactorSetup | null>(null)
  const [backupCodes, setBackupCodes] = useState<string[] | null>(null)
  // Inline action being performed when 2FA is already on.
  const [panel, setPanel] = useState<'none' | 'regen' | 'disable'>('none')
  const [code, setCode] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const refresh = () => authService.twoFactorStatus().then(setStatus).catch(() => setStatus(null))

  useEffect(() => { refresh() }, [])

  const resetForms = () => { setCode(''); setError(null); setPanel('none') }

  const startSetup = async () => {
    setBusy(true); setError(null)
    try {
      setSetup(await authService.setupTwoFactor())
    } catch (err) {
      setError(readError(err, 'Could not start two-factor setup.'))
    } finally {
      setBusy(false)
    }
  }

  const enable = async () => {
    setBusy(true); setError(null)
    try {
      const res = await authService.enableTwoFactor(code)
      setBackupCodes(res.backupCodes)
      setSetup(null)
      setCode('')
      await refresh()
    } catch (err) {
      setError(readError(err, 'Invalid code. Please try again.'))
    } finally {
      setBusy(false)
    }
  }

  const regenerate = async () => {
    setBusy(true); setError(null)
    try {
      const res = await authService.regenerateBackupCodes(code)
      setBackupCodes(res.backupCodes)
      resetForms()
      await refresh()
    } catch (err) {
      setError(readError(err, 'Invalid code. Please try again.'))
    } finally {
      setBusy(false)
    }
  }

  const disable = async () => {
    setBusy(true); setError(null)
    try {
      await authService.disableTwoFactor(code)
      resetForms()
      setBackupCodes(null)
      await refresh()
    } catch (err) {
      setError(readError(err, 'Invalid code. Please try again.'))
    } finally {
      setBusy(false)
    }
  }

  const codeField = (onSubmit: () => void, label: string, confirmLabel: string, danger = false) => (
    <form
      onSubmit={(e) => { e.preventDefault(); onSubmit() }}
      className="space-y-3 rounded-xl border border-white/70 bg-white/40 p-4"
    >
      <Input
        id="2fa-action-code"
        label={label}
        placeholder="123456"
        value={code}
        onChange={(e) => setCode(e.target.value)}
        required
        autoFocus
        inputMode="numeric"
        autoComplete="one-time-code"
      />
      {error && <p className="text-sm text-negative-600">{error}</p>}
      <div className="flex justify-end gap-2">
        <Button type="button" variant="secondary" onClick={resetForms}>Cancel</Button>
        <Button type="submit" loading={busy} variant={danger ? 'danger' : 'primary'}>{confirmLabel}</Button>
      </div>
    </form>
  )

  return (
    <Card>
      <h2 className="mb-1 text-base font-semibold text-primary-700">Two-Factor Authentication</h2>
      <p className="mb-4 text-xs text-primary-400">
        Add a one-time code from an authenticator app (Google Authenticator, Authy, 1Password) on top of your password.
      </p>

      {/* Backup codes shown once after enabling or regenerating. */}
      {backupCodes && (
        <div className="mb-4">
          <BackupCodesPanel codes={backupCodes} onDone={() => setBackupCodes(null)} />
        </div>
      )}

      {status === null && <p className="text-sm text-primary-400">Loading…</p>}

      {/* Setup in progress: show secret/QR data and ask for a confirmation code. */}
      {status && !status.enabled && setup && (
        <form onSubmit={(e) => { e.preventDefault(); enable() }} className="space-y-3">
          <p className="text-sm text-primary-600">
            In your authenticator app, add an account and enter this key:
          </p>
          <code className="block break-all rounded-lg bg-primary-50 px-3 py-2 text-sm tracking-widest text-primary-900">
            {setup.secret}
          </code>
          <p className="break-all text-xs text-primary-400">
            Or use this setup link: {setup.otpauthUri}
          </p>
          <Input
            id="2fa-enable-code"
            label="Enter the 6-digit code to confirm"
            placeholder="123456"
            value={code}
            onChange={(e) => setCode(e.target.value)}
            required
            autoFocus
            inputMode="numeric"
            autoComplete="one-time-code"
          />
          {error && <p className="text-sm text-negative-600">{error}</p>}
          <div className="flex justify-end gap-2">
            <Button type="button" variant="secondary" onClick={() => { setSetup(null); resetForms() }}>Cancel</Button>
            <Button type="submit" loading={busy}>Verify &amp; enable</Button>
          </div>
        </form>
      )}

      {/* Disabled and not yet setting up: offer to start. */}
      {status && !status.enabled && !setup && (
        <div className="flex items-center justify-between">
          <span className="text-sm text-primary-500">Two-factor authentication is off.</span>
          <Button type="button" onClick={startSetup} loading={busy}>Enable</Button>
        </div>
      )}

      {/* Enabled: show state + management actions. */}
      {status && status.enabled && (
        <div className="space-y-3">
          <div className="flex items-center justify-between">
            <span className="inline-flex items-center gap-2 text-sm font-medium text-positive-700">
              <span className="h-2 w-2 rounded-full bg-positive-500" /> Enabled
            </span>
            {panel === 'none' && (
              <div className="flex gap-2">
                <Button type="button" variant="secondary" onClick={() => { resetForms(); setPanel('regen') }}>
                  Regenerate codes
                </Button>
                <Button type="button" variant="danger" onClick={() => { resetForms(); setPanel('disable') }}>
                  Disable
                </Button>
              </div>
            )}
          </div>

          <p className={`text-xs ${status.remainingBackupCodes <= 3 ? 'text-negative-600' : 'text-primary-400'}`}>
            {status.remainingBackupCodes} backup code{status.remainingBackupCodes === 1 ? '' : 's'} remaining
            {status.remainingBackupCodes <= 3 && ' — consider regenerating them.'}
          </p>

          {panel === 'regen' &&
            codeField(regenerate, 'Enter a current code to regenerate backup codes', 'Regenerate')}
          {panel === 'disable' &&
            codeField(disable, 'Enter a current code to turn off two-factor', 'Disable 2FA', true)}
        </div>
      )}
    </Card>
  )
}

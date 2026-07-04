import { useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { paymentImportService } from '@/services/api/paymentImport.service'

/** Lets the user generate a webhook API key and shows how to auto-forward GPay messages. */
export function SmartImportSettings() {
  const [apiKey, setApiKey] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [copied, setCopied] = useState<string | null>(null)

  // The phone app must reach the backend directly; in dev that's the API on :8080.
  const webhookUrl = `${window.location.protocol}//${window.location.hostname}:8080/api/ingest/payment`

  const generate = async () => {
    setLoading(true)
    setError('')
    try {
      const res = await paymentImportService.generateApiKey()
      setApiKey(res.apiKey)
    } catch {
      setError('Could not generate an API key. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const copy = async (label: string, value: string) => {
    try {
      await navigator.clipboard.writeText(value)
      setCopied(label)
      setTimeout(() => setCopied(null), 1500)
    } catch {
      /* clipboard may be blocked; ignore */
    }
  }

  return (
    <Card>
      <h2 className="text-base font-semibold text-primary-800">Smart Import (auto-forward)</h2>
      <p className="mt-1 text-sm text-primary-500">
        Generate a key, then set up a phone automation app (MacroDroid / Tasker) to forward your
        Google&nbsp;Pay / UPI notifications here automatically. They'll appear in your Smart Import inbox to confirm.
      </p>

      {error && <p className="mt-3 rounded-lg bg-negative-50 px-3 py-2 text-sm text-negative-700">{error}</p>}

      <div className="mt-4">
        <Button onClick={generate} loading={loading} variant={apiKey ? 'secondary' : 'primary'}>
          {apiKey ? 'Regenerate key' : 'Generate API key'}
        </Button>
        {apiKey && (
          <p className="mt-2 text-xs text-warning-600">
            Regenerating invalidates the previous key. Copy this now — it won't be shown again.
          </p>
        )}
      </div>

      {apiKey && (
        <div className="mt-4 space-y-3 animate-fade-up">
          <Field label="API key" value={apiKey} copied={copied === 'key'} onCopy={() => copy('key', apiKey)} />
          <Field label="Webhook URL" value={webhookUrl} copied={copied === 'url'} onCopy={() => copy('url', webhookUrl)} />

          <div className="rounded-xl border border-primary-100 bg-primary-50/50 p-4">
            <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-600">Phone setup (MacroDroid / Tasker)</p>
            <ol className="ml-4 list-decimal space-y-1 text-xs text-primary-600">
              <li>Trigger: notification received from <span className="font-medium">Google Pay</span> (or your bank's SMS).</li>
              <li>Action: HTTP POST to the Webhook URL above.</li>
              <li>Header: <code className="rounded bg-white px-1">X-API-Key: {`<your key>`}</code></li>
              <li>Body (JSON): <code className="rounded bg-white px-1">{`{"rawText": "<notification text>"}`}</code></li>
            </ol>
            <p className="mt-3 text-xs text-primary-500">Test it from a terminal:</p>
            <pre className="mt-1 overflow-x-auto rounded-lg bg-primary-900 p-3 text-[11px] leading-relaxed text-primary-100">
{`curl -X POST ${webhookUrl} \\
  -H "X-API-Key: ${apiKey}" \\
  -H "Content-Type: application/json" \\
  -d '{"rawText":"Rs.500 debited to Swiggy on 24-06-26 UPI"}'`}
            </pre>
          </div>
        </div>
      )}
    </Card>
  )
}

function Field({ label, value, copied, onCopy }: { label: string; value: string; copied: boolean; onCopy: () => void }) {
  return (
    <div>
      <label className="mb-1 block text-xs font-medium text-primary-600">{label}</label>
      <div className="flex items-center gap-2">
        <code className="min-w-0 flex-1 truncate rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-xs text-primary-800">
          {value}
        </code>
        <Button size="sm" variant="secondary" onClick={onCopy}>{copied ? 'Copied!' : 'Copy'}</Button>
      </div>
    </div>
  )
}

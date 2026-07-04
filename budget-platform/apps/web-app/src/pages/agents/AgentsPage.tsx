import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import {
  agentService,
  AdvisorResult,
  AgentReport,
  Severity,
} from '@/services/api/agent.service'

const severityStyles: Record<Severity, string> = {
  GOOD: 'bg-positive-50/80 text-positive-700 border-green-200',
  INFO: 'bg-primary-50 text-primary-700 border-blue-200',
  WARNING: 'bg-warning-50/80 text-warning-600 border-amber-200',
  CRITICAL: 'bg-negative-50/80 text-negative-700 border-red-200',
}

const severityDot: Record<Severity, string> = {
  GOOD: 'bg-positive-500',
  INFO: 'bg-blue-500',
  WARNING: 'bg-warning-500',
  CRITICAL: 'bg-negative-500',
}

function ReportCard({ report }: { report: AgentReport }) {
  return (
    <Card>
      <div className="mb-3">
        <h3 className="text-base font-semibold text-primary-900">{report.displayName}</h3>
        <p className="text-sm text-primary-500">{report.headline}</p>
      </div>

      <ul className="space-y-2">
        {report.findings.map((f, i) => (
          <li
            key={i}
            className={`flex items-start gap-2 rounded-lg border px-3 py-2 text-sm ${severityStyles[f.severity]}`}
          >
            <span className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${severityDot[f.severity]}`} />
            <span>
              <span className="font-medium">{f.label}</span>
              <span className="block opacity-90">{f.detail}</span>
            </span>
          </li>
        ))}
      </ul>

      {report.recommendations.length > 0 && (
        <div className="mt-3 border-t border-white/40 pt-3">
          <p className="mb-1 text-xs font-semibold uppercase tracking-wide text-primary-400">
            Recommendations
          </p>
          <ul className="list-disc space-y-1 pl-5 text-sm text-primary-700">
            {report.recommendations.map((r, i) => (
              <li key={i}>{r}</li>
            ))}
          </ul>
        </div>
      )}
    </Card>
  )
}

export function AgentsPage() {
  const [result, setResult] = useState<AdvisorResult | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const runAdvisor = async () => {
    setLoading(true)
    setError(null)
    try {
      setResult(await agentService.advice())
    } catch {
      setError('Failed to run the advisor. Is the backend running?')
    } finally {
      setLoading(false)
    }
  }

  // Run automatically on first open.
  useEffect(() => {
    void runAdvisor()
  }, [])

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Financial Agents</h1>
          <p className="mt-1 text-sm text-primary-500">
            Specialised agents analyse your budgets, savings, tax exposure and investments, then
            synthesise a prioritised action plan.
          </p>
        </div>
        <Button onClick={runAdvisor} loading={loading}>
          Re-run agents
        </Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {result && (
        <Card className="border-primary-200 bg-primary-50/40">
          <div className="mb-2 flex items-center justify-between">
            <h2 className="text-base font-semibold text-primary-800">Advisor action plan</h2>
            <span className="text-xs text-primary-500">
              {result.provider === 'anthropic' ? `Live · ${result.model}` : `Local fallback (${result.model})`}
            </span>
          </div>
          <p className="whitespace-pre-wrap text-sm text-primary-800">{result.actionPlan}</p>
        </Card>
      )}

      {result && (
        <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
          {result.reports.map((r) => (
            <ReportCard key={r.agentKey} report={r} />
          ))}
        </div>
      )}

      {loading && !result && <p className="text-sm text-primary-400">Running agents…</p>}
    </div>
  )
}

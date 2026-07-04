import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { aiService } from '@/services/api/ai.service'

function errorMessage(err: unknown, fallback: string): string {
  return (
    (err as { response?: { data?: { message?: string } } })?.response?.data?.message ?? fallback
  )
}

interface QA {
  question: string
  answer: string
}

export function InsightsPage() {
  const [configured, setConfigured] = useState<boolean | null>(null)

  const [insights, setInsights] = useState<string[]>([])
  const [loadingInsights, setLoadingInsights] = useState(false)
  const [insightsError, setInsightsError] = useState<string | null>(null)

  const [question, setQuestion] = useState('')
  const [asking, setAsking] = useState(false)
  const [askError, setAskError] = useState<string | null>(null)
  const [history, setHistory] = useState<QA[]>([])

  useEffect(() => {
    aiService
      .status()
      .then((s) => setConfigured(s.configured))
      .catch(() => setConfigured(false))
  }, [])

  const generateInsights = async () => {
    setLoadingInsights(true)
    setInsightsError(null)
    try {
      const res = await aiService.insights()
      setInsights(res.insights)
    } catch (err) {
      setInsightsError(errorMessage(err, 'Failed to generate insights.'))
    } finally {
      setLoadingInsights(false)
    }
  }

  const handleAsk = async (e: React.FormEvent) => {
    e.preventDefault()
    const q = question.trim()
    if (!q) return
    setAsking(true)
    setAskError(null)
    try {
      const res = await aiService.ask(q)
      setHistory((prev) => [{ question: q, answer: res.answer }, ...prev])
      setQuestion('')
    } catch (err) {
      setAskError(errorMessage(err, 'Failed to get an answer.'))
    } finally {
      setAsking(false)
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">AI Insights</h1>
        <p className="mt-1 text-sm text-primary-500">
          Ask questions about your finances and get AI-generated insights — grounded only on your own
          wallets, transactions, budgets, and goals.
        </p>
      </div>

      {configured === false && (
        <Card className="border-warning-500/30 bg-warning-50/80">
          <p className="text-sm text-amber-800">
            AI features aren't configured yet. Set the{' '}
            <code className="rounded bg-amber-100 px-1">ANTHROPIC_API_KEY</code> environment variable on
            the backend and restart it to enable Insights.
          </p>
        </Card>
      )}

      {/* Auto-generated insights */}
      <Card>
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-lg font-semibold text-primary-900">Insights about this month</h2>
          <Button
            onClick={generateInsights}
            loading={loadingInsights}
            disabled={configured === false}
            size="sm"
          >
            {insights.length > 0 ? 'Regenerate' : 'Generate insights'}
          </Button>
        </div>
        {insightsError && <p className="mb-3 text-sm text-negative-600">{insightsError}</p>}
        {insights.length === 0 && !loadingInsights ? (
          <p className="text-sm text-primary-400">
            Click “Generate insights” for an AI summary of your spending, budgets, and goals.
          </p>
        ) : (
          <ul className="space-y-2">
            {insights.map((insight, i) => (
              <li key={i} className="flex gap-2 text-sm text-primary-800">
                <span className="text-primary-600">•</span>
                <span>{insight}</span>
              </li>
            ))}
          </ul>
        )}
      </Card>

      {/* Ask a question */}
      <Card>
        <h2 className="mb-3 text-lg font-semibold text-primary-900">Ask about your money</h2>
        <form onSubmit={handleAsk} className="flex gap-2">
          <input
            type="text"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="e.g. How much did I spend on food this month?"
            maxLength={1000}
            disabled={configured === false}
            className="flex-1 rounded-lg border border-white/70 px-3 py-2 text-sm text-primary-900 shadow-sm focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500 disabled:bg-white/40"
          />
          <Button type="submit" loading={asking} disabled={configured === false || !question.trim()}>
            Ask
          </Button>
        </form>
        {askError && <p className="mt-3 text-sm text-negative-600">{askError}</p>}

        {history.length > 0 && (
          <div className="mt-4 space-y-4">
            {history.map((qa, i) => (
              <div key={i} className="border-t border-white/40 pt-4">
                <p className="text-sm font-medium text-primary-900">{qa.question}</p>
                <p className="mt-1 whitespace-pre-wrap text-sm text-primary-700">{qa.answer}</p>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  )
}

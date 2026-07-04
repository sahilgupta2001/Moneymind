import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { EmptyState } from '@/components/ui/EmptyState'
import { Reveal } from '@/components/ui/Reveal'
import { paymentImportService, PendingImport } from '@/services/api/paymentImport.service'
import { walletService, Wallet } from '@/services/api/wallet.service'
import { categoryService, Category } from '@/services/api/category.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function SmartImportPage() {
  const [pending, setPending] = useState<PendingImport[]>([])
  const [wallets, setWallets] = useState<Wallet[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Paste box
  const [rawText, setRawText] = useState('')
  const [parsing, setParsing] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const [p, w, c] = await Promise.all([
        paymentImportService.listPending(),
        walletService.list(),
        categoryService.list(),
      ])
      setPending(p)
      setWallets(w.filter((x) => !x.archived))
      setCategories(c.filter((x) => !x.archived))
    } catch {
      setError('Failed to load Smart Import.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const handleParse = async (e: FormEvent) => {
    e.preventDefault()
    if (!rawText.trim()) return
    setParsing(true)
    setError('')
    try {
      await paymentImportService.parse(rawText.trim())
      setRawText('')
      await load()
    } catch {
      setError('Could not parse that message. Try again.')
    } finally {
      setParsing(false)
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Smart Import</h1>
        <p className="mt-1 text-sm text-primary-500">
          Paste a Google Pay / UPI message (or auto-forward them from your phone). Review and confirm each into a transaction.
        </p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {/* Paste & parse */}
      <Card className="animate-fade-up">
        <form onSubmit={handleParse} className="space-y-3">
          <label htmlFor="rawText" className="text-sm font-medium text-primary-700">
            Paste a payment message
          </label>
          <textarea
            id="rawText"
            value={rawText}
            onChange={(e) => setRawText(e.target.value)}
            rows={3}
            placeholder="e.g. Rs.500.00 debited from a/c XX1234 to Swiggy on 24-06-26. UPI Ref 4012..."
            className="w-full resize-none rounded-xl border border-white/70 bg-white/75 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur transition-all duration-200 ease-spring placeholder:text-primary-400/60 focus:border-primary-400/60 focus:bg-white/95 focus:shadow-glass focus:outline-none focus:ring-2 focus:ring-primary-500"
          />
          <div className="flex justify-end">
            <Button type="submit" loading={parsing} disabled={!rawText.trim()}>
              {parsing ? 'Parsing…' : 'Parse message'}
            </Button>
          </div>
        </form>
      </Card>

      {/* Pending inbox */}
      <div>
        <h2 className="mb-3 text-base font-semibold text-primary-800">
          Pending review {pending.length > 0 && <span className="text-primary-400">({pending.length})</span>}
        </h2>
        {loading ? (
          <Card><p className="text-sm text-primary-400">Loading…</p></Card>
        ) : pending.length === 0 ? (
          <Card>
            <EmptyState
              compact
              title="Nothing to review"
              description="Parsed messages will appear here for one-tap confirmation."
            />
          </Card>
        ) : (
          <div className="space-y-3">
            {pending.map((item, i) => (
              <Reveal key={item.id} delay={i * 60}>
                <ImportRow
                  item={item}
                  wallets={wallets}
                  categories={categories}
                  onChanged={load}
                  onError={setError}
                />
              </Reveal>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}

interface RowProps {
  item: PendingImport
  wallets: Wallet[]
  categories: Category[]
  onChanged: () => Promise<void>
  onError: (msg: string) => void
}

function ImportRow({ item, wallets, categories, onChanged, onError }: RowProps) {
  const isIncome = item.direction === 'CREDIT'
  const [walletId, setWalletId] = useState<number | ''>(item.suggestedWalletId ?? wallets[0]?.id ?? '')
  const [categoryId, setCategoryId] = useState<number | ''>(item.suggestedCategoryId ?? '')
  const [busy, setBusy] = useState(false)

  const matchingCategories = categories.filter((c) => c.type === (isIncome ? 'INCOME' : 'EXPENSE'))

  const confirm = async () => {
    if (!walletId) {
      onError('Pick a wallet to confirm this import.')
      return
    }
    setBusy(true)
    try {
      await paymentImportService.confirm(item.id, Number(walletId), categoryId === '' ? null : Number(categoryId))
      await onChanged()
    } catch {
      onError('Could not confirm this import.')
      setBusy(false)
    }
  }

  const dismiss = async () => {
    setBusy(true)
    try {
      await paymentImportService.reject(item.id)
      await onChanged()
    } catch {
      onError('Could not dismiss this import.')
      setBusy(false)
    }
  }

  return (
    <Card className="transition-all duration-300 hover:shadow-glass-lg">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-2">
            <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-semibold ${isIncome ? 'bg-positive-50 text-positive-700' : 'bg-negative-50 text-negative-600'}`}>
              {isIncome ? 'Income' : 'Expense'}
            </span>
            {item.source === 'WEBHOOK' && (
              <span className="inline-flex items-center rounded-full bg-primary-100 px-2 py-0.5 text-xs font-medium text-primary-600">
                Auto-forwarded
              </span>
            )}
            <span className="text-xs text-primary-400">{Math.round(item.confidence * 100)}% confidence</span>
          </div>
          <p className="mt-2 text-lg font-bold tabular-nums text-primary-900">
            {item.amount != null ? (
              <>
                {item.currency ? `${item.currency} ` : ''}
                {money(item.amount)}
              </>
            ) : (
              <span className="text-base font-medium text-negative-600">No amount detected</span>
            )}
          </p>
          <p className="text-sm text-primary-600">{item.merchant ?? 'Unknown merchant'}{item.occurredOn ? ` · ${item.occurredOn}` : ''}</p>
          <p className="mt-1 line-clamp-2 text-xs text-primary-400">{item.rawText}</p>
        </div>
      </div>

      <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2">
        <div>
          <label className="mb-1 block text-xs font-medium text-primary-600">{isIncome ? 'To wallet' : 'From wallet'}</label>
          <select
            value={walletId}
            onChange={(e) => setWalletId(e.target.value ? Number(e.target.value) : '')}
            className="w-full rounded-xl border border-white/70 bg-white/75 px-3 py-2 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
          >
            <option value="">Select wallet…</option>
            {wallets.map((w) => (
              <option key={w.id} value={w.id}>{w.name} ({w.currency})</option>
            ))}
          </select>
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-primary-600">Category (optional)</label>
          <select
            value={categoryId}
            onChange={(e) => setCategoryId(e.target.value ? Number(e.target.value) : '')}
            className="w-full rounded-xl border border-white/70 bg-white/75 px-3 py-2 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
          >
            <option value="">Uncategorized</option>
            {matchingCategories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
        </div>
      </div>

      <div className="mt-4 flex justify-end gap-2">
        <Button variant="ghost" size="sm" onClick={dismiss} disabled={busy}>Dismiss</Button>
        <Button size="sm" onClick={confirm} loading={busy} disabled={item.amount == null}>Confirm</Button>
      </div>
    </Card>
  )
}

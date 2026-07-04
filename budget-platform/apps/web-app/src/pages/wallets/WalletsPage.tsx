import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import {
  walletService,
  Wallet,
  WalletType,
  WalletPayload,
} from '@/services/api/wallet.service'

const WALLET_TYPES: WalletType[] = ['CASH', 'BANK', 'CARD', 'SAVINGS', 'INVESTMENT', 'OTHER']

const emptyForm: WalletPayload = {
  name: '',
  type: 'CASH',
  currency: 'USD',
  balance: 0,
}

function formatBalance(wallet: Wallet): string {
  try {
    return new Intl.NumberFormat(undefined, {
      style: 'currency',
      currency: wallet.currency,
    }).format(wallet.balance)
  } catch {
    return `${wallet.balance} ${wallet.currency}`
  }
}

export function WalletsPage() {
  const [wallets, setWallets] = useState<Wallet[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<WalletPayload>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const loadWallets = async () => {
    setLoading(true)
    setError(null)
    try {
      setWallets(await walletService.list())
    } catch {
      setError('Failed to load wallets.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadWallets()
  }, [])

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm)
    setFormError(null)
    setShowForm(true)
  }

  const openEdit = (wallet: Wallet) => {
    setEditingId(wallet.id)
    setForm({
      name: wallet.name,
      type: wallet.type,
      currency: wallet.currency,
      balance: wallet.balance,
      color: wallet.color,
      icon: wallet.icon,
    })
    setFormError(null)
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setSaving(true)
    setFormError(null)
    try {
      const payload: WalletPayload = {
        ...form,
        currency: form.currency.trim().toUpperCase(),
        balance: Number(form.balance ?? 0),
      }
      if (editingId !== null) {
        await walletService.update(editingId, payload)
      } else {
        await walletService.create(payload)
      }
      setShowForm(false)
      await loadWallets()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save wallet.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const handleArchiveToggle = async (wallet: Wallet) => {
    try {
      if (wallet.archived) {
        await walletService.unarchive(wallet.id)
      } else {
        await walletService.archive(wallet.id)
      }
      await loadWallets()
    } catch {
      setError('Failed to update wallet.')
    }
  }

  const handleDelete = async (wallet: Wallet) => {
    if (!window.confirm(`Delete wallet "${wallet.name}"? This cannot be undone.`)) return
    try {
      await walletService.remove(wallet.id)
      await loadWallets()
    } catch {
      setError('Failed to delete wallet.')
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Wallets</h1>
          <p className="mt-1 text-sm text-primary-500">Manage the accounts that hold your money.</p>
        </div>
        <Button onClick={openCreate}>New Wallet</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading wallets…</p>
      ) : wallets.length === 0 ? (
        <Card>
          <p className="text-sm text-primary-400">
            No wallets yet. Create your first wallet to start tracking balances.
          </p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {wallets.map((wallet) => (
            <Card key={wallet.id} className={wallet.archived ? 'opacity-60' : ''}>
              <div className="flex items-start justify-between">
                <div>
                  <p className="text-sm font-medium text-primary-500">{wallet.type}</p>
                  <h2 className="text-lg font-semibold text-primary-900">{wallet.name}</h2>
                </div>
                {wallet.archived && (
                  <span className="rounded-full bg-primary-100/60 px-2 py-0.5 text-xs text-primary-500">
                    Archived
                  </span>
                )}
              </div>
              <p className="mt-3 text-2xl font-bold text-primary-900">{formatBalance(wallet)}</p>
              <div className="mt-4 flex gap-2">
                <Button variant="secondary" size="sm" onClick={() => openEdit(wallet)}>
                  Edit
                </Button>
                <Button variant="ghost" size="sm" onClick={() => handleArchiveToggle(wallet)}>
                  {wallet.archived ? 'Unarchive' : 'Archive'}
                </Button>
                <Button variant="ghost" size="sm" className="!text-negative-600 hover:!bg-negative-50" onClick={() => handleDelete(wallet)}>
                  Delete
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 backdrop-blur-sm p-4">
          <Card className="w-full max-w-md">
            <h2 className="mb-4 text-lg font-semibold text-primary-900">
              {editingId !== null ? 'Edit Wallet' : 'New Wallet'}
            </h2>
            <form onSubmit={handleSubmit} className="space-y-4">
              <Input
                id="wallet-name"
                label="Name"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                required
                maxLength={100}
              />

              <div className="flex flex-col gap-1">
                <label htmlFor="wallet-type" className="text-sm font-medium text-primary-700">
                  Type
                </label>
                <select
                  id="wallet-type"
                  value={form.type}
                  onChange={(e) => setForm({ ...form, type: e.target.value as WalletType })}
                  className="rounded-lg border border-white/70 px-3 py-2 text-sm text-primary-900 shadow-sm focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500"
                >
                  {WALLET_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {type}
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-4">
                <Input
                  id="wallet-currency"
                  label="Currency"
                  value={form.currency}
                  onChange={(e) => setForm({ ...form, currency: e.target.value.toUpperCase() })}
                  required
                  maxLength={3}
                  placeholder="USD"
                />
                <Input
                  id="wallet-balance"
                  label="Balance"
                  type="number"
                  step="0.01"
                  value={form.balance ?? 0}
                  onChange={(e) => setForm({ ...form, balance: Number(e.target.value) })}
                />
              </div>

              {formError && <p className="text-sm text-negative-600">{formError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setShowForm(false)}>
                  Cancel
                </Button>
                <Button type="submit" loading={saving}>
                  {editingId !== null ? 'Save Changes' : 'Create Wallet'}
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}
    </div>
  )
}

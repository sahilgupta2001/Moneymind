import { useEffect, useMemo, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import {
  categoryService,
  Category,
  CategoryType,
  CategoryPayload,
} from '@/services/api/category.service'

const CATEGORY_TYPES: CategoryType[] = ['EXPENSE', 'INCOME']

// Curated palette for category colors — balanced hues that read well as small dots.
const PRESET_COLORS = [
  '#ef4444', // red
  '#f97316', // orange
  '#f59e0b', // amber
  '#eab308', // yellow
  '#22c55e', // green
  '#10b981', // emerald
  '#14b8a6', // teal
  '#06b6d4', // cyan
  '#3b82f6', // blue
  '#6366f1', // indigo
  '#8b5cf6', // violet
  '#ec4899', // pink
  '#64748b', // slate
  '#78716c', // stone
]

const DEFAULT_COLOR = '#3b82f6'

const HEX_RE = /^#[0-9a-fA-F]{6}$/

const emptyForm: CategoryPayload = {
  name: '',
  type: 'EXPENSE',
  parentId: null,
  color: DEFAULT_COLOR,
}

interface CategoryNode extends Category {
  children: Category[]
}

function buildTree(categories: Category[], type: CategoryType): CategoryNode[] {
  const ofType = categories.filter((c) => c.type === type)
  const roots = ofType.filter((c) => c.parentId === null)
  return roots.map((root) => ({
    ...root,
    children: ofType.filter((c) => c.parentId === root.id),
  }))
}

export function CategoriesPage() {
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<CategoryPayload>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const loadCategories = async () => {
    setLoading(true)
    setError(null)
    try {
      setCategories(await categoryService.list())
    } catch {
      setError('Failed to load categories.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadCategories()
  }, [])

  // Top-level categories of the form's current type, eligible to be a parent.
  const parentOptions = useMemo(
    () =>
      categories.filter(
        (c) => c.type === form.type && c.parentId === null && c.id !== editingId,
      ),
    [categories, form.type, editingId],
  )

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm)
    setFormError(null)
    setShowForm(true)
  }

  const openEdit = (category: Category) => {
    setEditingId(category.id)
    setForm({
      name: category.name,
      type: category.type,
      parentId: category.parentId,
      color: category.color ?? DEFAULT_COLOR,
      icon: category.icon,
      gstRate: category.gstRate,
      hsnSac: category.hsnSac,
      deductionSection: category.deductionSection,
    })
    setFormError(null)
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setSaving(true)
    setFormError(null)
    try {
      const color = form.color && HEX_RE.test(form.color) ? form.color : DEFAULT_COLOR
      const payload: CategoryPayload = { ...form, name: form.name.trim(), color }
      if (editingId !== null) {
        await categoryService.update(editingId, payload)
      } else {
        await categoryService.create(payload)
      }
      setShowForm(false)
      await loadCategories()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save category.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const handleArchiveToggle = async (category: Category) => {
    try {
      if (category.archived) {
        await categoryService.unarchive(category.id)
      } else {
        await categoryService.archive(category.id)
      }
      await loadCategories()
    } catch {
      setError('Failed to update category.')
    }
  }

  const handleDelete = async (category: Category) => {
    if (!window.confirm(`Delete category "${category.name}"?`)) return
    try {
      await categoryService.remove(category.id)
      await loadCategories()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to delete category.'
      setError(message)
    }
  }

  const renderRow = (category: Category, isChild: boolean) => (
    <div
      key={category.id}
      className={`flex items-center justify-between rounded-lg border border-white/40 px-3 py-2 ${
        isChild ? 'ml-6' : ''
      } ${category.archived ? 'opacity-50' : ''}`}
    >
      <div className="flex items-center gap-2">
        <span
          className="inline-block h-3 w-3 rounded-full"
          style={{ backgroundColor: category.color ?? '#cbd5e1' }}
        />
        <span className="text-sm font-medium text-primary-800">{category.name}</span>
        {category.archived && (
          <span className="rounded-full bg-primary-100/60 px-2 py-0.5 text-xs text-primary-500">Archived</span>
        )}
      </div>
      <div className="flex gap-1">
        <Button variant="ghost" size="sm" onClick={() => openEdit(category)}>
          Edit
        </Button>
        <Button variant="ghost" size="sm" onClick={() => handleArchiveToggle(category)}>
          {category.archived ? 'Unarchive' : 'Archive'}
        </Button>
        <Button variant="ghost" size="sm" className="!text-negative-600 hover:!bg-negative-50" onClick={() => handleDelete(category)}>
          Delete
        </Button>
      </div>
    </div>
  )

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Categories</h1>
          <p className="mt-1 text-sm text-primary-500">Organize income and expenses into categories.</p>
        </div>
        <Button onClick={openCreate}>New Category</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading categories…</p>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          {CATEGORY_TYPES.map((type) => {
            const tree = buildTree(categories, type)
            return (
              <Card key={type}>
                <h2 className="mb-4 text-base font-semibold text-primary-700">
                  {type === 'EXPENSE' ? 'Expenses' : 'Income'}
                </h2>
                {tree.length === 0 ? (
                  <p className="text-sm text-primary-400">No {type.toLowerCase()} categories yet.</p>
                ) : (
                  <div className="space-y-1">
                    {tree.map((root) => (
                      <div key={root.id} className="space-y-1">
                        {renderRow(root, false)}
                        {root.children.map((child) => renderRow(child, true))}
                      </div>
                    ))}
                  </div>
                )}
              </Card>
            )
          })}
        </div>
      )}

      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 backdrop-blur-sm p-4">
          <Card className="glass-strong w-full max-w-md">
            <h2 className="mb-4 text-lg font-semibold text-primary-900">
              {editingId !== null ? 'Edit Category' : 'New Category'}
            </h2>
            <form onSubmit={handleSubmit} className="space-y-4">
              <Input
                id="category-name"
                label="Name"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                required
                maxLength={100}
              />

              <div className="flex flex-col gap-1">
                <label htmlFor="category-type" className="text-sm font-medium text-primary-700">
                  Type
                </label>
                <select
                  id="category-type"
                  value={form.type}
                  onChange={(e) =>
                    setForm({ ...form, type: e.target.value as CategoryType, parentId: null })
                  }
                  className="rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500"
                >
                  {CATEGORY_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {type === 'EXPENSE' ? 'Expense' : 'Income'}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex flex-col gap-1">
                <label htmlFor="category-parent" className="text-sm font-medium text-primary-700">
                  Parent category (optional)
                </label>
                <select
                  id="category-parent"
                  value={form.parentId ?? ''}
                  onChange={(e) =>
                    setForm({ ...form, parentId: e.target.value ? Number(e.target.value) : null })
                  }
                  className="rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500"
                >
                  <option value="">None (top-level)</option>
                  {parentOptions.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex flex-col gap-2">
                <label className="text-sm font-medium text-primary-700">Color</label>

                {/* Preset palette */}
                <div className="flex flex-wrap gap-2">
                  {PRESET_COLORS.map((c) => {
                    const selected = (form.color ?? '').toLowerCase() === c.toLowerCase()
                    return (
                      <button
                        key={c}
                        type="button"
                        onClick={() => setForm({ ...form, color: c })}
                        aria-label={`Use color ${c}`}
                        aria-pressed={selected}
                        title={c}
                        className={`flex h-7 w-7 cursor-pointer items-center justify-center rounded-full shadow-soft transition-transform duration-150 hover:scale-110 focus:outline-none focus:ring-2 focus:ring-primary-500 focus:ring-offset-2 ${
                          selected ? 'ring-2 ring-primary-600 ring-offset-2' : ''
                        }`}
                        style={{ backgroundColor: c }}
                      >
                        {selected && (
                          <svg viewBox="0 0 24 24" fill="none" stroke="white" strokeWidth={3} strokeLinecap="round" strokeLinejoin="round" className="h-3.5 w-3.5 drop-shadow">
                            <path d="M20 6 9 17l-5-5" />
                          </svg>
                        )}
                      </button>
                    )
                  })}
                </div>

                {/* Custom color + live preview */}
                <div className="mt-1 flex items-center gap-3">
                  <label
                    className="relative flex h-9 cursor-pointer items-center gap-2 rounded-xl border border-white/70 bg-white/70 px-3 shadow-soft backdrop-blur"
                    title="Pick a custom color"
                  >
                    <span
                      className="inline-block h-4 w-4 rounded-full ring-1 ring-black/5"
                      style={{ backgroundColor: form.color && HEX_RE.test(form.color) ? form.color : DEFAULT_COLOR }}
                    />
                    <span className="text-sm text-primary-600">Custom</span>
                    <input
                      type="color"
                      value={form.color && HEX_RE.test(form.color) ? form.color : DEFAULT_COLOR}
                      onChange={(e) => setForm({ ...form, color: e.target.value })}
                      className="absolute inset-0 h-full w-full cursor-pointer opacity-0"
                      aria-label="Custom color picker"
                    />
                  </label>
                  <span className="flex items-center gap-2 text-sm text-primary-500">
                    <span
                      className="inline-block h-4 w-4 rounded-full ring-1 ring-black/5"
                      style={{ backgroundColor: form.color && HEX_RE.test(form.color) ? form.color : '#cbd5e1' }}
                    />
                    Preview
                  </span>
                </div>
              </div>

              {/* Tax / GST defaults — auto-applied to new transactions in this category */}
              <div className="rounded-xl border border-primary-100 bg-primary-50/40 p-3">
                <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">
                  Tax / GST defaults (optional)
                </p>
                <div className="grid grid-cols-2 gap-3">
                  <Input
                    id="category-gst"
                    label="GST rate %"
                    type="number"
                    step="0.01"
                    min={0}
                    max={100}
                    placeholder="18"
                    value={form.gstRate ?? ''}
                    onChange={(e) => setForm({ ...form, gstRate: e.target.value === '' ? null : Number(e.target.value) })}
                  />
                  <Input
                    id="category-hsn"
                    label="HSN / SAC"
                    placeholder="998314"
                    value={form.hsnSac ?? ''}
                    onChange={(e) => setForm({ ...form, hsnSac: e.target.value || null })}
                    maxLength={20}
                  />
                </div>
                {form.type === 'EXPENSE' && (
                  <div className="mt-3">
                    <Input
                      id="category-section"
                      label="Deduction section (e.g. 80C, 80D)"
                      placeholder="80C"
                      value={form.deductionSection ?? ''}
                      onChange={(e) => setForm({ ...form, deductionSection: e.target.value.toUpperCase() || null })}
                      maxLength={20}
                    />
                  </div>
                )}
              </div>

              {formError && <p className="text-sm text-negative-600">{formError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setShowForm(false)}>
                  Cancel
                </Button>
                <Button type="submit" loading={saving}>
                  {editingId !== null ? 'Save Changes' : 'Create Category'}
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}
    </div>
  )
}

import { useEffect, useRef, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { Reveal } from '@/components/ui/Reveal'
import { vaultService, VaultDocument, VaultDocType } from '@/services/api/vault.service'

const DOC_TYPES: { value: VaultDocType; label: string }[] = [
  { value: 'FORM16', label: 'Form 16' },
  { value: 'FORM26AS', label: 'Form 26AS' },
  { value: 'BANK_STATEMENT', label: 'Bank statement' },
  { value: 'INVOICE', label: 'Invoice' },
  { value: 'GST_RETURN', label: 'GST return' },
  { value: 'ITR', label: 'ITR' },
  { value: 'OTHER', label: 'Other' },
]

const typeLabel: Record<VaultDocType, string> = Object.fromEntries(
  DOC_TYPES.map((d) => [d.value, d.label])
) as Record<VaultDocType, string>

const typeStyle: Record<VaultDocType, string> = {
  FORM16: 'bg-primary-100 text-primary-700',
  FORM26AS: 'bg-positive-50 text-positive-700',
  BANK_STATEMENT: 'bg-gold-100 text-gold-700',
  INVOICE: 'bg-warning-50 text-warning-600',
  GST_RETURN: 'bg-primary-100 text-primary-700',
  ITR: 'bg-negative-50 text-negative-600',
  OTHER: 'bg-primary-100/60 text-primary-500',
}

function fileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(0)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function VaultPage() {
  const [docs, setDocs] = useState<VaultDocument[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [docType, setDocType] = useState<VaultDocType>('FORM16')
  const [label, setLabel] = useState('')
  const [financialYear, setFinancialYear] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [uploading, setUploading] = useState(false)
  const fileRef = useRef<HTMLInputElement>(null)

  const load = async () => {
    setLoading(true)
    try {
      setDocs(await vaultService.list())
      setError('')
    } catch {
      setError('Failed to load the document vault.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [])

  const resetForm = () => {
    setDocType('FORM16'); setLabel(''); setFinancialYear(''); setFile(null)
    if (fileRef.current) fileRef.current.value = ''
  }

  const handleUpload = async (e: FormEvent) => {
    e.preventDefault()
    if (!file) { setError('Choose a file to upload.'); return }
    setUploading(true)
    setError('')
    try {
      await vaultService.upload({ docType, label: label.trim() || undefined, financialYear: financialYear.trim() || undefined, file })
      resetForm()
      setShowForm(false)
      await load()
    } catch {
      setError('Upload failed. Allowed: PDF, PNG, JPEG, WebP (max 5 MB).')
    } finally {
      setUploading(false)
    }
  }

  const handleDelete = async (id: number) => {
    try {
      await vaultService.remove(id)
      await load()
    } catch {
      setError('Could not delete that document.')
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Document Vault</h1>
          <p className="mt-1 text-sm text-primary-500">
            Keep tax & finance documents in one place — Form 16, 26AS, bank statements, invoices, ITR.
          </p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Upload document'}</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={handleUpload} className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <div className="flex flex-col gap-1">
                <label htmlFor="v-type" className="text-sm font-medium text-primary-700">Type</label>
                <select
                  id="v-type"
                  value={docType}
                  onChange={(e) => setDocType(e.target.value as VaultDocType)}
                  className="rounded-xl border border-white/70 bg-white/75 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
                >
                  {DOC_TYPES.map((d) => <option key={d.value} value={d.value}>{d.label}</option>)}
                </select>
              </div>
              <Input id="v-label" label="Label (optional)" placeholder="e.g. HDFC salary" value={label} onChange={(e) => setLabel(e.target.value)} maxLength={200} />
              <Input id="v-fy" label="Financial year (optional)" placeholder="2024-25" value={financialYear} onChange={(e) => setFinancialYear(e.target.value)} maxLength={9} />
            </div>
            <div className="flex flex-col gap-1">
              <label htmlFor="v-file" className="text-sm font-medium text-primary-700">File (PDF / image, max 5 MB)</label>
              <input
                id="v-file"
                ref={fileRef}
                type="file"
                accept="application/pdf,image/png,image/jpeg,image/webp"
                onChange={(e) => setFile(e.target.files?.[0] ?? null)}
                className="text-sm text-primary-600 file:mr-3 file:rounded-lg file:border-0 file:bg-primary-600 file:px-4 file:py-2 file:text-sm file:font-medium file:text-white hover:file:bg-primary-700"
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="secondary" onClick={() => { resetForm(); setShowForm(false) }}>Cancel</Button>
              <Button type="submit" loading={uploading} disabled={!file}>Upload</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : docs.length === 0 ? (
        <Card>
          <EmptyState
            compact
            title="No documents yet"
            description="Upload Form 16, 26AS, bank statements, invoices, or your ITR to keep them safe."
          />
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {docs.map((doc, i) => (
            <Reveal key={doc.id} delay={(i % 3) * 60}>
              <Card className="flex h-full flex-col transition-all duration-300 hover:shadow-glass-lg">
                <div className="mb-2 flex items-center justify-between gap-2">
                  <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${typeStyle[doc.docType]}`}>
                    {typeLabel[doc.docType]}
                  </span>
                  {doc.financialYear && <span className="text-xs text-primary-400">FY {doc.financialYear}</span>}
                </div>
                <p className="truncate text-sm font-medium text-primary-900" title={doc.label ?? doc.originalName}>
                  {doc.label || doc.originalName}
                </p>
                <p className="mt-0.5 truncate text-xs text-primary-400">{doc.originalName} · {fileSize(doc.sizeBytes)}</p>
                <div className="mt-3 flex items-center gap-2 pt-1">
                  <Button size="sm" variant="secondary" onClick={() => vaultService.view(doc.id)}>View</Button>
                  <Button size="sm" variant="ghost" onClick={() => handleDelete(doc.id)}>Delete</Button>
                </div>
              </Card>
            </Reveal>
          ))}
        </div>
      )}
    </div>
  )
}

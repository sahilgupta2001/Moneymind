import { useEffect, useRef, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { documentService, DocumentMeta } from '@/services/api/document.service'

const ACCEPT = 'image/png,image/jpeg,image/webp,application/pdf'

interface ReceiptsModalProps {
  transactionId: number
  transactionLabel: string
  onClose: () => void
}

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(0)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function ReceiptsModal({ transactionId, transactionLabel, onClose }: ReceiptsModalProps) {
  const [documents, setDocuments] = useState<DocumentMeta[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const fileRef = useRef<HTMLInputElement>(null)

  const load = async () => {
    setError(null)
    try {
      setDocuments(await documentService.list(transactionId))
    } catch {
      setError('Failed to load receipts.')
    }
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      await load()
      setLoading(false)
    })()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [transactionId])

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return
    setBusy(true)
    setError(null)
    try {
      await documentService.upload(transactionId, file)
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to upload the file.'
      setError(message)
    } finally {
      setBusy(false)
      if (fileRef.current) fileRef.current.value = ''
    }
  }

  const handleView = async (doc: DocumentMeta) => {
    setError(null)
    try {
      const blob = await documentService.download(doc.id)
      const url = URL.createObjectURL(blob)
      window.open(url, '_blank', 'noopener,noreferrer')
      // Give the new tab time to load before releasing the object URL.
      setTimeout(() => URL.revokeObjectURL(url), 60_000)
    } catch {
      setError('Failed to open the receipt.')
    }
  }

  const handleDelete = async (doc: DocumentMeta) => {
    if (!window.confirm(`Delete "${doc.originalName}"?`)) return
    setBusy(true)
    setError(null)
    try {
      await documentService.remove(doc.id)
      await load()
    } catch {
      setError('Failed to delete the receipt.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 backdrop-blur-sm p-4">
      <Card className="w-full max-w-md">
        <div className="mb-1 flex items-start justify-between">
          <h2 className="text-lg font-semibold text-primary-900">Receipts</h2>
          <button onClick={onClose} className="text-primary-400 hover:text-primary-500" aria-label="Close">
            ✕
          </button>
        </div>
        <p className="mb-4 truncate text-sm text-primary-500">{transactionLabel}</p>

        {loading ? (
          <p className="text-sm text-primary-400">Loading…</p>
        ) : documents.length === 0 ? (
          <p className="text-sm text-primary-400">No receipts attached yet.</p>
        ) : (
          <ul className="divide-y divide-gray-100">
            {documents.map((doc) => (
              <li key={doc.id} className="flex items-center justify-between gap-2 py-2">
                <div className="min-w-0">
                  <p className="truncate text-sm text-primary-900">{doc.originalName}</p>
                  <p className="text-xs text-primary-400">{formatSize(doc.sizeBytes)}</p>
                </div>
                <div className="flex shrink-0 gap-1">
                  <Button variant="ghost" size="sm" onClick={() => handleView(doc)}>
                    View
                  </Button>
                  <Button variant="ghost" size="sm" onClick={() => handleDelete(doc)} disabled={busy}>
                    Delete
                  </Button>
                </div>
              </li>
            ))}
          </ul>
        )}

        {error && <p className="mt-3 text-sm text-negative-600">{error}</p>}

        <div className="mt-4 flex items-center justify-between gap-2 border-t border-white/40 pt-4">
          <input
            ref={fileRef}
            type="file"
            accept={ACCEPT}
            onChange={handleUpload}
            disabled={busy}
            className="block w-full text-sm text-primary-500 file:mr-3 file:rounded-lg file:border-0 file:bg-primary-50 file:px-3 file:py-1.5 file:text-sm file:font-medium file:text-primary-700 hover:file:bg-primary-100 disabled:opacity-50"
          />
          <Button variant="secondary" size="sm" onClick={onClose}>
            Done
          </Button>
        </div>
        <p className="mt-2 text-xs text-primary-400">PNG, JPEG, WebP or PDF · up to 5 MB.</p>
      </Card>
    </div>
  )
}

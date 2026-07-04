import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { ragService, RagStats, Chunk, RetrievedChunk } from '@/services/api/rag.service'

const textareaClass =
  'w-full rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

export function KnowledgeBasePage() {
  const [stats, setStats] = useState<RagStats | null>(null)
  const [chunks, setChunks] = useState<Chunk[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  // Ingest form
  const [sourceType, setSourceType] = useState('NOTE')
  const [sourceId, setSourceId] = useState('')
  const [text, setText] = useState('')
  const [ingesting, setIngesting] = useState(false)
  const [ingestMsg, setIngestMsg] = useState<string | null>(null)

  // Search
  const [query, setQuery] = useState('')
  const [results, setResults] = useState<RetrievedChunk[] | null>(null)
  const [searching, setSearching] = useState(false)

  const load = async () => {
    setLoading(true)
    setError(null)
    try {
      const [s, c] = await Promise.all([ragService.stats(), ragService.chunks()])
      setStats(s)
      setChunks(c)
    } catch {
      setError('Failed to load the knowledge base.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const handleIngest = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!text.trim()) {
      setIngestMsg('Enter some text to ingest.')
      return
    }
    setIngesting(true)
    setIngestMsg(null)
    try {
      const res = await ragService.ingest({
        sourceType: sourceType.trim() || 'NOTE',
        sourceId: sourceId.trim() || undefined,
        text,
      })
      setIngestMsg(`Stored ${res.chunksCreated} chunk(s) using ${res.model} (${res.dimension}-dim).`)
      setText('')
      setSourceId('')
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to ingest text.'
      setIngestMsg(message)
    } finally {
      setIngesting(false)
    }
  }

  const handleSearch = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!query.trim()) return
    setSearching(true)
    setError(null)
    try {
      setResults(await ragService.retrieve(query.trim(), 5))
    } catch {
      setError('Search failed.')
    } finally {
      setSearching(false)
    }
  }

  const handleClear = async () => {
    if (!window.confirm('Delete all chunks in your knowledge base?')) return
    try {
      await ragService.clear()
      setResults(null)
      await load()
    } catch {
      setError('Failed to clear the knowledge base.')
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Knowledge Base</h1>
        <p className="mt-1 text-sm text-primary-500">
          Retrieval foundation (RAG): text is split into chunks, embedded into vectors locally, and
          searched by semantic similarity. No external AI is used here — this is the substrate the
          assistant will draw on.
        </p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      <Card>
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-primary-700">Index</h2>
            <p className="mt-1 text-xs text-primary-400">
              {loading
                ? 'Loading…'
                : stats
                  ? `${stats.chunkCount} chunk(s) · model ${stats.embeddingModel} · ${stats.dimension} dimensions`
                  : '—'}
            </p>
          </div>
          {!loading && chunks.length > 0 && (
            <button
              type="button"
              onClick={handleClear}
              className="text-xs font-medium text-negative-600 hover:text-negative-700"
            >
              Clear all
            </button>
          )}
        </div>
      </Card>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Search</h2>
        <form onSubmit={handleSearch} className="flex gap-3">
          <input
            className={textareaClass}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="e.g. dining out spending last month"
          />
          <Button type="submit" loading={searching}>Search</Button>
        </form>
        {results !== null && (
          <div className="mt-4">
            {results.length === 0 ? (
              <p className="text-sm text-primary-400">No matching chunks.</p>
            ) : (
              <ul className="space-y-3">
                {results.map((r) => (
                  <li key={r.chunkId} className="rounded-lg border border-white/40 p-3">
                    <div className="mb-1 flex items-center justify-between">
                      <span className="text-xs font-medium text-primary-500">
                        {r.sourceType}
                        {r.sourceId ? ` · ${r.sourceId}` : ''} · #{r.chunkIndex}
                      </span>
                      <span className="text-xs font-semibold text-primary-600">
                        score {r.score.toFixed(3)}
                      </span>
                    </div>
                    <p className="text-sm text-primary-700">{r.content}</p>
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}
      </Card>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Ingest Text</h2>
        <form onSubmit={handleIngest} className="space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              id="source-type"
              label="Source type"
              value={sourceType}
              onChange={(e) => setSourceType(e.target.value)}
              placeholder="NOTE"
            />
            <Input
              id="source-id"
              label="Source id (optional)"
              value={sourceId}
              onChange={(e) => setSourceId(e.target.value)}
              placeholder="re-ingesting this id replaces its chunks"
            />
          </div>
          <div>
            <label htmlFor="ingest-text" className="mb-1 block text-sm font-medium text-primary-700">
              Text
            </label>
            <textarea
              id="ingest-text"
              className={textareaClass}
              rows={5}
              value={text}
              onChange={(e) => setText(e.target.value)}
              placeholder="Paste notes, statements, or any text to make searchable…"
            />
          </div>
          <div className="flex items-center justify-between">
            {ingestMsg ? <p className="text-sm text-primary-500">{ingestMsg}</p> : <span />}
            <Button type="submit" loading={ingesting}>Ingest</Button>
          </div>
        </form>
      </Card>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Stored Chunks</h2>
        {loading ? (
          <p className="text-sm text-primary-400">Loading…</p>
        ) : chunks.length === 0 ? (
          <p className="text-sm text-primary-400">Nothing ingested yet.</p>
        ) : (
          <ul className="divide-y divide-gray-100">
            {chunks.map((c) => (
              <li key={c.id} className="py-3">
                <p className="mb-1 text-xs font-medium text-primary-500">
                  {c.sourceType}
                  {c.sourceId ? ` · ${c.sourceId}` : ''} · #{c.chunkIndex} · {c.tokenCount} tokens
                </p>
                <p className="text-sm text-primary-700">{c.content}</p>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  )
}

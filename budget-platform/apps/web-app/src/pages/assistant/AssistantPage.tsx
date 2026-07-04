import { useEffect, useRef, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import {
  assistantService,
  AssistantStatus,
  AssistantSource,
  ConversationSummary,
  ChatMessage,
} from '@/services/api/chat.service'

const inputClass =
  'w-full rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

// Assistant replies carry the grounding that produced them, so we can show sources inline.
interface DisplayMessage extends ChatMessage {
  financeGrounded?: boolean
  sources?: AssistantSource[]
}

export function AssistantPage() {
  const [status, setStatus] = useState<AssistantStatus | null>(null)
  const [conversations, setConversations] = useState<ConversationSummary[]>([])
  const [activeId, setActiveId] = useState<number | null>(null)
  const [messages, setMessages] = useState<DisplayMessage[]>([])
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const endRef = useRef<HTMLDivElement>(null)

  const loadConversations = async () => {
    try {
      setConversations(await assistantService.conversations())
    } catch {
      /* non-fatal */
    }
  }

  const refreshStatus = async () => {
    try {
      setStatus(await assistantService.status())
    } catch {
      /* status is best-effort */
    }
  }

  useEffect(() => {
    void (async () => {
      await refreshStatus()
      await loadConversations()
    })()
  }, [])

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const openConversation = async (id: number) => {
    setError(null)
    try {
      const detail = await assistantService.conversation(id)
      setActiveId(id)
      setMessages(detail.messages)
    } catch {
      setError('Failed to load conversation.')
    }
  }

  const startNew = () => {
    setActiveId(null)
    setMessages([])
    setError(null)
  }

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault()
    const text = input.trim()
    if (!text) return

    // Optimistically show the user's message.
    const optimistic: DisplayMessage = {
      id: Date.now(),
      role: 'USER',
      content: text,
      model: null,
      createdAt: new Date().toISOString(),
    }
    setMessages((prev) => [...prev, optimistic])
    setInput('')
    setSending(true)
    setError(null)
    try {
      const reply = await assistantService.send(text, activeId ?? undefined)
      const assistant: DisplayMessage = {
        id: Date.now() + 1,
        role: 'ASSISTANT',
        content: reply.reply,
        model: reply.model,
        createdAt: new Date().toISOString(),
        financeGrounded: reply.financeGrounded,
        sources: reply.sources,
      }
      setMessages((prev) => [...prev, assistant])
      if (activeId === null) {
        setActiveId(reply.conversationId)
      }
      await loadConversations()
    } catch {
      setError('Failed to get a response.')
    } finally {
      setSending(false)
    }
  }

  const handleDelete = async (id: number) => {
    try {
      await assistantService.deleteConversation(id)
      if (id === activeId) startNew()
      await loadConversations()
    } catch {
      setError('Failed to delete conversation.')
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Financial Assistant</h1>
        <p className="mt-1 text-sm text-primary-500">
          Grounded chat: every answer is built from your live finances and your knowledge base.{' '}
          {status && (
            <span className={status.live ? 'text-positive-600' : 'text-warning-600'}>
              {status.live
                ? `Live · ${status.model}`
                : `Local fallback (${status.model}) — set ANTHROPIC_API_KEY for real answers`}
            </span>
          )}
        </p>
        {status && (
          <div className="mt-2 flex flex-wrap gap-2 text-xs">
            <span className="inline-flex items-center rounded-full bg-positive-50/80 px-2 py-0.5 font-medium text-positive-700">
              ✓ Finance snapshot grounding
            </span>
            <span
              className={`inline-flex items-center rounded-full px-2 py-0.5 font-medium ${
                status.knowledgeChunks > 0
                  ? 'bg-primary-50 text-primary-700'
                  : 'bg-primary-100/60 text-primary-500'
              }`}
            >
              {status.knowledgeChunks > 0
                ? `✓ Knowledge base (${status.knowledgeChunks} chunks)`
                : 'Knowledge base empty — add notes on the Knowledge Base page'}
            </span>
          </div>
        )}
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-[260px_1fr]">
        <Card className="h-fit">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-base font-semibold text-primary-700">Conversations</h2>
            <button
              type="button"
              onClick={startNew}
              className="text-xs font-medium text-primary-600 hover:text-primary-700"
            >
              + New
            </button>
          </div>
          {conversations.length === 0 ? (
            <p className="text-sm text-primary-400">No conversations yet.</p>
          ) : (
            <ul className="space-y-1">
              {conversations.map((c) => (
                <li
                  key={c.id}
                  className={`group flex items-center justify-between rounded-lg px-2 py-1.5 text-sm ${
                    c.id === activeId ? 'bg-primary-50 text-primary-700' : 'text-primary-500 hover:bg-primary-50'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => openConversation(c.id)}
                    className="min-w-0 flex-1 truncate text-left"
                  >
                    {c.title}
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(c.id)}
                    className="ml-2 hidden text-xs text-negative-500 hover:text-negative-700 group-hover:inline"
                  >
                    ✕
                  </button>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card className="flex h-[32rem] flex-col">
          <div className="flex-1 space-y-3 overflow-y-auto pr-1">
            {messages.length === 0 ? (
              <p className="text-sm text-primary-400">
                Ask anything about your money — e.g. "How am I doing on my budgets?" or "What did I
                spend most on this month?"
              </p>
            ) : (
              messages.map((m) => (
                <div
                  key={m.id}
                  className={`flex flex-col ${m.role === 'USER' ? 'items-end' : 'items-start'}`}
                >
                  <div
                    className={`max-w-[80%] whitespace-pre-wrap rounded-lg px-3 py-2 text-sm ${
                      m.role === 'USER'
                        ? 'bg-primary-600 text-white'
                        : 'bg-primary-100/60 text-primary-800'
                    }`}
                  >
                    {m.content}
                  </div>
                  {m.role === 'ASSISTANT' && m.sources && m.sources.length > 0 && (
                    <details className="mt-1 max-w-[80%] text-xs text-primary-500">
                      <summary className="cursor-pointer select-none hover:text-primary-700">
                        {m.sources.length} knowledge source{m.sources.length > 1 ? 's' : ''} used
                      </summary>
                      <ul className="mt-1 space-y-1 border-l-2 border-white/60 pl-2">
                        {m.sources.map((s) => (
                          <li key={s.chunkId}>
                            <span className="font-medium text-primary-500">
                              {s.sourceType}
                              {s.sourceId ? `#${s.sourceId}` : ''}
                            </span>{' '}
                            <span className="text-primary-400">({s.score.toFixed(2)})</span>
                            <span className="block text-primary-400">{s.snippet}</span>
                          </li>
                        ))}
                      </ul>
                    </details>
                  )}
                </div>
              ))
            )}
            {sending && <p className="text-xs text-primary-400">Assistant is thinking…</p>}
            <div ref={endRef} />
          </div>

          <form onSubmit={handleSend} className="mt-4 flex gap-3">
            <input
              className={inputClass}
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Type a message…"
              disabled={sending}
            />
            <Button type="submit" loading={sending}>Send</Button>
          </form>
        </Card>
      </div>
    </div>
  )
}

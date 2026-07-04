import { get, post, del } from './client'

export interface ChatStatus {
  provider: string
  model: string
  live: boolean
}

export interface ChatReply {
  conversationId: number
  title: string
  reply: string
  model: string
  provider: string
}

export interface AssistantStatus {
  provider: string
  model: string
  live: boolean
  financeGrounding: boolean
  knowledgeChunks: number
}

export interface AssistantSource {
  chunkId: number
  sourceType: string
  sourceId: string | null
  chunkIndex: number
  score: number
  snippet: string
}

export interface AssistantReply {
  conversationId: number
  title: string
  reply: string
  model: string
  provider: string
  financeGrounded: boolean
  knowledgeUsed: number
  sources: AssistantSource[]
}

export interface ConversationSummary {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}

export interface ChatMessage {
  id: number
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  model: string | null
  createdAt: string
}

export interface ConversationDetail {
  id: number
  title: string
  createdAt: string
  updatedAt: string
  messages: ChatMessage[]
}

export const chatService = {
  status: () => get<ChatStatus>('/chat/status'),
  send: (message: string, conversationId?: number) =>
    post<ChatReply>('/chat', { message, conversationId }),
  conversations: () => get<ConversationSummary[]>('/chat/conversations'),
  conversation: (id: number) => get<ConversationDetail>(`/chat/conversations/${id}`),
  deleteConversation: (id: number) => del<void>(`/chat/conversations/${id}`),
}

/**
 * Phase 19 Financial Assistant — grounded chat. Same conversation store as the raw gateway,
 * but each reply is grounded on the live finance snapshot + retrieved knowledge-base chunks.
 */
export const assistantService = {
  status: () => get<AssistantStatus>('/assistant/status'),
  send: (message: string, conversationId?: number) =>
    post<AssistantReply>('/assistant/chat', { message, conversationId }),
  conversations: () => get<ConversationSummary[]>('/assistant/conversations'),
  conversation: (id: number) => get<ConversationDetail>(`/assistant/conversations/${id}`),
  deleteConversation: (id: number) => del<void>(`/assistant/conversations/${id}`),
}

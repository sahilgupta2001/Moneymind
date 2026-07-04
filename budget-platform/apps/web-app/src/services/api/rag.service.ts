import { get, post, del } from './client'

export interface RagStats {
  embeddingModel: string
  dimension: number
  chunkCount: number
}

export interface IngestPayload {
  sourceType: string
  sourceId?: string
  text: string
}

export interface IngestResult {
  chunksCreated: number
  chunkIds: number[]
  model: string
  dimension: number
}

export interface Chunk {
  id: number
  sourceType: string
  sourceId: string | null
  chunkIndex: number
  content: string
  tokenCount: number
  createdAt: string
}

export interface RetrievedChunk {
  chunkId: number
  sourceType: string
  sourceId: string | null
  chunkIndex: number
  content: string
  score: number
}

export const ragService = {
  stats: () => get<RagStats>('/rag/stats'),
  ingest: (payload: IngestPayload) => post<IngestResult>('/rag/ingest', payload),
  retrieve: (query: string, topK?: number) =>
    post<RetrievedChunk[]>('/rag/retrieve', { query, topK }),
  chunks: () => get<Chunk[]>('/rag/chunks'),
  clear: () => del<void>('/rag/chunks'),
}

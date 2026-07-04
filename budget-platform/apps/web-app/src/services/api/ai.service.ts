import { get, post } from './client'

export interface AiStatus {
  configured: boolean
}

export interface AiAnswer {
  answer: string
}

export interface Insights {
  insights: string[]
}

export const aiService = {
  status: () => get<AiStatus>('/ai/status'),

  ask: (question: string) => post<AiAnswer>('/ai/ask', { question }),

  insights: () => get<Insights>('/ai/insights'),
}

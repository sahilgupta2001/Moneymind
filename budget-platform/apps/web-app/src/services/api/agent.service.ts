import { get } from './client'

export type Severity = 'GOOD' | 'INFO' | 'WARNING' | 'CRITICAL'

export interface AgentSummary {
  key: string
  displayName: string
  description: string
}

export interface AgentFinding {
  label: string
  detail: string
  severity: Severity
}

export interface AgentReport {
  agentKey: string
  displayName: string
  headline: string
  findings: AgentFinding[]
  recommendations: string[]
}

export interface AdvisorResult {
  reports: AgentReport[]
  actionPlan: string
  provider: string
  model: string
}

/**
 * Phase 20 Agent Framework — specialised agents (budget/savings/tax/investment) that analyse
 * the user's real data, plus a synthesised advisor action plan via the AI gateway.
 */
export const agentService = {
  list: () => get<AgentSummary[]>('/agents'),
  reports: () => get<AgentReport[]>('/agents/reports'),
  advice: () => get<AdvisorResult>('/agents/advice'),
  run: (key: string) => get<AgentReport>(`/agents/${key}`),
}

import { get } from './client'

export interface AuditLogEntry {
  id: number
  eventType: string
  entityType: string | null
  entityId: number | null
  summary: string | null
  createdAt: string
}

export const auditService = {
  list: (limit = 100) => get<AuditLogEntry[]>(`/audit?limit=${limit}`),
}

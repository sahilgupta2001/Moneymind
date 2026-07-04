import { get } from './client'

export type ComplianceCategory = 'GST' | 'TDS' | 'INCOME_TAX' | 'ROC' | 'PAYROLL'

export interface ComplianceDueItem {
  key: string
  title: string
  category: ComplianceCategory
  dueDate: string // ISO date
  daysUntil: number
}

export const complianceService = {
  calendar: (days = 120) => get<ComplianceDueItem[]>(`/compliance/calendar?days=${days}`),
}

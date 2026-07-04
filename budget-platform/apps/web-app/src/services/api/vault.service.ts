import { apiClient, get, del } from './client'

export type VaultDocType =
  | 'FORM16'
  | 'FORM26AS'
  | 'BANK_STATEMENT'
  | 'INVOICE'
  | 'GST_RETURN'
  | 'ITR'
  | 'OTHER'

export interface VaultDocument {
  id: number
  docType: VaultDocType
  label: string | null
  financialYear: string | null
  originalName: string
  contentType: string
  sizeBytes: number
  createdAt: string
}

export interface VaultUpload {
  docType: VaultDocType
  label?: string
  financialYear?: string
  file: File
}

export const vaultService = {
  list: () => get<VaultDocument[]>('/vault'),

  upload: ({ docType, label, financialYear, file }: VaultUpload) => {
    const form = new FormData()
    form.append('docType', docType)
    if (label) form.append('label', label)
    if (financialYear) form.append('financialYear', financialYear)
    form.append('file', file)
    return apiClient.post<VaultDocument>('/vault', form).then((r) => r.data)
  },

  // Opens the document inline (sends the JWT via the axios client).
  view: async (id: number) => {
    const res = await apiClient.get(`/vault/${id}/download`, { responseType: 'blob' })
    const url = URL.createObjectURL(res.data as Blob)
    window.open(url, '_blank')
    setTimeout(() => URL.revokeObjectURL(url), 60_000)
  },

  remove: (id: number) => del<void>(`/vault/${id}`),
}

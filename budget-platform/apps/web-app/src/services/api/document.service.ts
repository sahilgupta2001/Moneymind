import { apiClient, get, del } from './client'

export interface DocumentMeta {
  id: number
  transactionId: number
  originalName: string
  contentType: string
  sizeBytes: number
  createdAt: string
}

export const documentService = {
  list: (transactionId: number) =>
    get<DocumentMeta[]>(`/transactions/${transactionId}/documents`),

  upload: async (transactionId: number, file: File): Promise<DocumentMeta> => {
    const formData = new FormData()
    formData.append('file', file)
    const response = await apiClient.post<DocumentMeta>(
      `/transactions/${transactionId}/documents`,
      formData,
    )
    return response.data
  },

  // Fetches the file as a Blob (auth header is attached by the client interceptor).
  download: (id: number) => get<Blob>(`/documents/${id}`, { responseType: 'blob' }),

  remove: (id: number) => del<void>(`/documents/${id}`),
}

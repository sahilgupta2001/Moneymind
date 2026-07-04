import { get } from './client'

export interface HealthResponse {
  status: string
}

export async function fetchHealth(): Promise<HealthResponse> {
  return get<HealthResponse>('/health')
}

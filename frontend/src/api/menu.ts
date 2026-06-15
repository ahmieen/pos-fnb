import { useQuery } from '@tanstack/react-query'
import { apiFetch } from '../lib/http'

export interface MenuItem {
  id: number
  categoryId: number
  categoryName: string
  name: string
  description: string | null
  priceCents: number
  currency: string
  station: string
  targetPrepMinutes: number
  available: boolean
}

export interface MenuCategory {
  id: number
  name: string
  displayOrder: number
  active: boolean
  items: MenuItem[]
}

/** Fetches the full menu grouped by category (`GET /api/v1/menu`). */
export function useMenu() {
  return useQuery({
    queryKey: ['menu'],
    queryFn: () => apiFetch<MenuCategory[]>('/menu'),
  })
}

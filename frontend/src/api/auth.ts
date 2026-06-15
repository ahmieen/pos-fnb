import { useMutation } from '@tanstack/react-query'
import { apiFetch } from '../lib/http'

export interface LoginInput {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  username: string
  role: string
}

export function useLogin() {
  return useMutation({
    mutationFn: (input: LoginInput) =>
      apiFetch<LoginResponse>('/auth/login', { method: 'POST', body: input }),
  })
}

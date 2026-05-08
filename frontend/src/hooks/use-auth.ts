'use client'

import { useRouter } from 'next/navigation'
import { useAuthStore } from '@/store/auth.store'
import { authService } from '@/services/auth.service'
import type { LoginPayload, RegisterPayload } from '@/types/auth.types'

const AUTH_COOKIE = 'auth_token'
const COOKIE_MAX_AGE = 60 * 60 * 24 // 24 horas

function setAuthCookie(token: string) {
  document.cookie = `${AUTH_COOKIE}=${token}; path=/; max-age=${COOKIE_MAX_AGE}; SameSite=Strict`
}

function clearAuthCookie() {
  document.cookie = `${AUTH_COOKIE}=; Max-Age=0; path=/`
}

export function useAuth() {
  const { isAuthenticated, _hasHydrated, setTokens, logout: storeLogout } = useAuthStore()
  const router = useRouter()

  const login = async (payload: LoginPayload) => {
    const tokens = await authService.login(payload)
    setAuthCookie(tokens.access_token)
    setTokens(tokens.access_token, tokens.refresh_token)
    router.push('/dashboard')
  }

  const register = async (payload: RegisterPayload) => {
    const tokens = await authService.register(payload)
    setAuthCookie(tokens.access_token)
    setTokens(tokens.access_token, tokens.refresh_token)
    router.push('/dashboard')
  }

  const signOut = () => {
    clearAuthCookie()
    storeLogout()
    router.push('/login')
  }

  return { isAuthenticated, _hasHydrated, login, register, signOut }
}

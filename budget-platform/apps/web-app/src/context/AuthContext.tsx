import { createContext, useContext, useState, useCallback, ReactNode } from 'react'
import { authService, UserInfo, LoginPayload, RegisterPayload } from '@/services/api/auth.service'

interface AuthState {
  user: UserInfo | null
  isAuthenticated: boolean
}

interface AuthContextValue extends AuthState {
  login: (payload: LoginPayload) => Promise<void>
  register: (payload: RegisterPayload) => Promise<void>
  googleLogin: (credential: string) => Promise<void>
  logout: () => Promise<void>
  updateUser: (userInfo: UserInfo) => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

// Always start logged out on a fresh load: clear any persisted session so
// opening the app always lands on the login page.
function clearStoredSession(): null {
  localStorage.removeItem('access_token')
  localStorage.removeItem('refresh_token')
  localStorage.removeItem('user')
  return null
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(clearStoredSession)

  const persist = useCallback((accessToken: string, refreshToken: string, userInfo: UserInfo) => {
    localStorage.setItem('access_token', accessToken)
    localStorage.setItem('refresh_token', refreshToken)
    localStorage.setItem('user', JSON.stringify(userInfo))
    setUser(userInfo)
  }, [])

  const clear = useCallback(() => {
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    localStorage.removeItem('user')
    setUser(null)
  }, [])

  const login = useCallback(async (payload: LoginPayload) => {
    const res = await authService.login(payload)
    persist(res.accessToken, res.refreshToken, res.user)
  }, [persist])

  const register = useCallback(async (payload: RegisterPayload) => {
    const res = await authService.register(payload)
    persist(res.accessToken, res.refreshToken, res.user)
  }, [persist])

  const googleLogin = useCallback(async (credential: string) => {
    const res = await authService.googleAuth(credential)
    persist(res.accessToken, res.refreshToken, res.user)
  }, [persist])

  const logout = useCallback(async () => {
    try {
      await authService.logout()
    } finally {
      clear()
    }
  }, [clear])

  const updateUser = useCallback((userInfo: UserInfo) => {
    localStorage.setItem('user', JSON.stringify(userInfo))
    setUser(userInfo)
  }, [])

  return (
    <AuthContext.Provider value={{ user, isAuthenticated: user !== null, login, register, googleLogin, logout, updateUser }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}

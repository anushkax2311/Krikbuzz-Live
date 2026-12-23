import { create } from 'zustand'
import type { AuthResponse, User } from '../types/api'

interface AuthState {
  token: string | null
  user: User | null
  login: (response: AuthResponse) => void
  logout: () => void
  setUser: (user: User) => void
}

const KEY = 'krikbuzz.session'

// Browser storage can be missing or blocked (private windows), so every access is guarded.
function load(): Pick<AuthState, 'token' | 'user'> {
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) ?? 'null')
    if (saved?.token && saved?.user) return saved
  } catch { /* fall through to signed out */ }
  return { token: null, user: null }
}

export const useAuth = create<AuthState>((set) => ({
  ...load(),
  login: ({ token, user }) => {
    try { localStorage.setItem(KEY, JSON.stringify({ token, user })) } catch { /* session lasts until reload */ }
    set({ token, user })
  },
  setUser: (user) => set((s) => {
    try { if (s.token) localStorage.setItem(KEY, JSON.stringify({ token: s.token, user })) } catch { /* kept in memory */ }
    return { user }
  }),
  logout: () => {
    try { localStorage.removeItem(KEY) } catch { /* nothing to clear */ }
    set({ token: null, user: null })
  },
}))

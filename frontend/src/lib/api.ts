import axios, { AxiosError } from 'axios'
import { useAuth } from '../stores/auth'
import type { Summary, User, AuthResponse, BallFrame, Analytics, WhatIfRequest, WhatIfResult, WinProbability, Pulse, ReactionType, ChatMessage, LeaderboardEntry, MatchSummary, PredictionView, Problem, Scorecard } from '../types/api'

const http = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL ?? '' })

// The token is attached here once, so no component ever handles it.
http.interceptors.request.use((config) => {
  const token = useAuth.getState().token
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(undefined, (error: AxiosError) => {
  // An expired or rejected token on a request that carried one means the session is over.
  if (error.response?.status === 401 && useAuth.getState().token) useAuth.getState().logout()
  return Promise.reject(error)
})

/** A readable message for any failure, using the server's own explanation when it gave one. */
export function describeError(error: unknown): string {
  const problem = (error as AxiosError<Problem>).response?.data
  if (problem?.errors) return Object.values(problem.errors).join('. ')
  if (problem?.detail) return problem.detail
  if (axios.isAxiosError(error) && !error.response) return 'Cannot reach the server. Check your connection.'
  return 'Something went wrong. Try again.'
}

export const api = {
  signup: (body: { email: string; password: string; name: string }) =>
    http.post<AuthResponse>('/api/auth/signup', body).then((r) => r.data),
  login: (body: { email: string; password: string }) =>
    http.post<AuthResponse>('/api/auth/login', body).then((r) => r.data),
  matches: () => http.get<MatchSummary[]>('/api/matches').then((r) => r.data),
  tail: (matchId: string, count: number) =>
    http.get<{ balls: BallFrame[] }>(`/api/matches/${matchId}/balls`, { params: { tail: count } }).then((r) => r.data.balls),
  predict: (matchId: string, body: { innings: number; over: number; bucket: string }) =>
    http.post<PredictionView>(`/api/matches/${matchId}/predictions`, body).then((r) => r.data),
  myPredictions: (matchId: string) => http.get<PredictionView[]>(`/api/matches/${matchId}/predictions`).then((r) => r.data),
  leaderboard: (matchId: string) => http.get<LeaderboardEntry[]>(`/api/matches/${matchId}/leaderboard`).then((r) => r.data),
  chat: (matchId: string) => http.get<ChatMessage[]>(`/api/matches/${matchId}/chat`).then((r) => r.data),
  say: (matchId: string, text: string) => http.post<ChatMessage>(`/api/matches/${matchId}/chat`, { text }).then((r) => r.data),
  analytics: (matchId: string) => http.get<Analytics>(`/api/matches/${matchId}/analytics`).then((r) => r.data),
  ask: (matchId: string, question: string) =>
    http.post<{ answer: string }>(`/api/matches/${matchId}/ask`, { question }).then((r) => r.data.answer),
  winProbability: (matchId: string) => http.get<WinProbability>(`/api/matches/${matchId}/win-probability`).then((r) => r.data),
  whatIf: (matchId: string, body: WhatIfRequest) => http.post<WhatIfResult>(`/api/matches/${matchId}/what-if`, body).then((r) => r.data),
  react: (matchId: string, type: ReactionType) => http.post(`/api/matches/${matchId}/reactions`, { type }).then(() => undefined),
  pulse: (matchId: string) => http.get<Pulse>(`/api/matches/${matchId}/pulse`).then((r) => r.data),
  me: () => http.get<User>('/api/users/me').then((r) => r.data),
  rename: (name: string) => http.patch<User>('/api/users/me', { name }).then((r) => r.data),
  simulate: (matchId: string, balls: number) =>
    http.post<{ fromSeq: number; toSeq: number }>(`/api/matches/${matchId}/simulate`, { balls }).then((r) => r.data),
  summaries: (matchId: string) => http.get<Summary[]>(`/api/matches/${matchId}/summaries`).then((r) => r.data),
  pushKey: () => http.get<{ key: string }>('/api/push/public-key').then((r) => r.data.key),
  subscribePush: (endpoint: string) => http.post('/api/push/subscriptions', { endpoint }).then(() => undefined),
  unsubscribePush: (endpoint: string) => http.delete('/api/push/subscriptions', { data: { endpoint } }).then(() => undefined),
  scorecard: (matchId: string) => http.get<Scorecard>(`/api/matches/${matchId}/scorecard`).then((r) => r.data),
}

/** ws:// or wss:// for the current page, or for VITE_API_BASE_URL when the API is on another host. */
export function socketUrl(path: string): string {
  const base = import.meta.env.VITE_API_BASE_URL || window.location.origin
  return base.replace(/^http/, 'ws') + path
}

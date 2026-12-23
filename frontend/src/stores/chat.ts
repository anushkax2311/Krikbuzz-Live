import { create } from 'zustand'
import type { ChatMessage } from '../types/api'

interface ChatState { messages: ChatMessage[]; seed: (m: ChatMessage[]) => void; add: (m: ChatMessage) => void }

export const useChat = create<ChatState>((set) => ({
  messages: [],
  seed: (messages) => set({ messages }),
  // A message can arrive twice (live push and history reload), so ids decide.
  add: (m) => set((s) => (s.messages.some((x) => x.id === m.id) ? s : { messages: [...s.messages, m].slice(-200) })),
}))

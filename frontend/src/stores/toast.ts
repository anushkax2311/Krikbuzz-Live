import { create } from 'zustand'

export interface Toast { id: number; kind: 'info' | 'error' | 'success'; text: string }

export const useToasts = create<{ items: Toast[]; push: (kind: Toast['kind'], text: string) => void; dismiss: (id: number) => void }>(
  (set) => ({
    items: [],
    push: (kind, text) => {
      const id = Date.now() + Math.random()
      set((s) => ({ items: [...s.items.slice(-3), { id, kind, text }] }))
      setTimeout(() => set((s) => ({ items: s.items.filter((t) => t.id !== id) })), 5000)
    },
    dismiss: (id) => set((s) => ({ items: s.items.filter((t) => t.id !== id) })),
  }),
)

import { X } from 'lucide-react'
import { useToasts } from '../stores/toast'

export function Toaster() {
  const { items, dismiss } = useToasts()
  return (
    <div className="pointer-events-none fixed inset-x-4 bottom-4 z-50 flex flex-col items-end gap-2" role="region" aria-label="Notifications">
      {items.map((t) => (
        <div key={t.id} role={t.kind === 'error' ? 'alert' : 'status'}
          className={`pointer-events-auto flex max-w-sm items-start gap-3 rounded-xl border bg-turf px-4 py-3 text-sm shadow-2xl ${t.kind === 'error' ? 'border-wicket' : 'border-lime/50'}`}>
          <span className="flex-1">{t.text}</span>
          <button onClick={() => dismiss(t.id)} aria-label="Dismiss" className="text-mute hover:text-chalk"><X size={16} /></button>
        </div>
      ))}
    </div>
  )
}

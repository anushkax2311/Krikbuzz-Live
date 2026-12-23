import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../stores/auth'

/** Only a convenience for the UI. The server enforces access on every request regardless. */
export function RequireAuth({ children }: { children: ReactNode }) {
  const token = useAuth((s) => s.token)
  if (token) return <>{children}</>
  return (
    <main className="mx-auto max-w-md px-4 py-24 text-center">
      <h1 className="font-display text-4xl font-bold">Log in to continue</h1>
      <p className="mt-3 text-mute">You need an account for this page.</p>
      <div className="mt-6 flex justify-center gap-3">
        <Link to="/login" className="rounded-full bg-lime px-6 py-3 font-semibold text-pitch">Log in</Link>
        <Link to="/signup" className="rounded-full border border-line px-6 py-3 font-semibold">Sign up</Link>
      </div>
    </main>
  )
}

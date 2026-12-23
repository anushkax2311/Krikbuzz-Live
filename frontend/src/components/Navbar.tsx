import { LogOut, Menu, X } from 'lucide-react'
import { useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../stores/auth'

const links = [
  { to: '/match', label: 'Match centre' },
  { to: '/analytics', label: 'Analytics' },
  { to: '/what-if', label: 'What if' },
  { to: '/companion', label: 'Ask' },
  { to: '/predictions', label: 'Predict' },
  { to: '/leaderboard', label: 'Leaderboard' },
  { to: '/pulse', label: 'Fan pulse' },
  { to: '/chat', label: 'Fan chat' },
]

export function Navbar() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)
  const item = ({ isActive }: { isActive: boolean }) =>
    `rounded-md px-3 py-2 text-sm font-medium ${isActive ? 'text-lime' : 'text-chalk/80 hover:text-chalk'}`
  return (
    <header className="sticky top-0 z-40 border-b border-line bg-pitch/90 backdrop-blur">
      <nav aria-label="Main" className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <Link to="/" className="flex items-center gap-2" aria-label="Krikbuzz Live home">
          <span className="h-4 w-4 rounded-full bg-lime" />
          <span className="font-display text-2xl font-bold tracking-wide">Krikbuzz <span className="text-lime">Live</span></span>
        </Link>
        <div className="hidden items-center gap-1 lg:flex">
          {links.map((l) => <NavLink key={l.to} to={l.to} className={item}>{l.label}</NavLink>)}
          {user ? (
            <>
              {user.role === 'ADMIN' && <NavLink to="/admin" className={item}>Admin</NavLink>}
              <NavLink to="/profile" className={item}>{user.name}</NavLink>
              <button onClick={logout} className="inline-flex items-center gap-1 rounded-md px-3 py-2 text-sm text-chalk/80 hover:text-chalk">
                <LogOut size={15} /> Log out
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={item}>Log in</NavLink>
              <Link to="/signup" className="ml-2 rounded-full bg-lime px-4 py-2 text-sm font-semibold text-pitch hover:bg-lime-dim">Sign up</Link>
            </>
          )}
        </div>
        <button className="lg:hidden" aria-label={open ? 'Close menu' : 'Open menu'} aria-expanded={open} onClick={() => setOpen(!open)}>
          {open ? <X /> : <Menu />}
        </button>
      </nav>
      {open && (
        <div className="flex flex-col gap-1 border-t border-line px-4 py-3 lg:hidden" onClick={() => setOpen(false)}>
          {links.map((l) => <NavLink key={l.to} to={l.to} className={item}>{l.label}</NavLink>)}
          {user ? (
            <>
              {user.role === 'ADMIN' && <NavLink to="/admin" className={item}>Admin</NavLink>}
              <NavLink to="/profile" className={item}>Profile</NavLink>
              <button onClick={logout} className="px-3 py-2 text-left text-sm">Log out</button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={item}>Log in</NavLink>
              <NavLink to="/signup" className={item}>Sign up</NavLink>
            </>
          )}
        </div>
      )}
    </header>
  )
}

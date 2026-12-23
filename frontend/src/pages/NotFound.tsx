import { Link } from 'react-router-dom'
export default function NotFound() {
  return (
    <main className="mx-auto max-w-xl px-4 py-24 text-center">
      <h1 className="font-display text-6xl font-bold">No such page</h1>
      <p className="mt-3 text-mute">The link may be old or mistyped.</p>
      <Link to="/" className="mt-6 inline-block rounded-full bg-lime px-6 py-3 font-semibold text-pitch">Back to home</Link>
    </main>
  )
}

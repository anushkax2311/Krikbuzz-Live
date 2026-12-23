import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Skeleton } from '../components/Skeleton'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'
import { useToasts } from '../stores/toast'

const schema = z.object({ name: z.string().trim().min(1, 'Enter your name').max(60, 'Use 60 characters or fewer') })

export default function Profile() {
  const setUser = useAuth((s) => s.setUser)
  const push = useToasts((s) => s.push)
  const me = useQuery({ queryKey: ['me'], queryFn: api.me })
  const { register, handleSubmit, reset, formState: { errors, isSubmitting, isDirty } } = useForm<{ name: string }>({ resolver: zodResolver(schema) })
  useEffect(() => { if (me.data) reset({ name: me.data.name }) }, [me.data, reset])

  const save = handleSubmit(async ({ name }) => {
    try {
      const user = await api.rename(name)
      setUser(user)
      reset({ name: user.name })
      push('success', 'Name saved.')
    } catch (e) {
      push('error', describeError(e))
    }
  })

  if (me.isLoading) return <main className="mx-auto max-w-lg px-4 py-8"><Skeleton className="h-48" /></main>
  if (me.error || !me.data) {
    return (
      <main className="mx-auto max-w-lg px-4 py-8">
        <div role="alert" className="rounded-2xl border border-wicket p-6">
          <p className="font-semibold">Your profile could not be loaded.</p>
          <p className="mt-1 text-sm text-mute">{describeError(me.error)}</p>
          <button onClick={() => void me.refetch()} className="mt-4 rounded-full bg-lime px-5 py-2 text-sm font-semibold text-pitch">Try again</button>
        </div>
      </main>
    )
  }
  return (
    <main className="mx-auto max-w-lg space-y-6 px-4 py-8">
      <h1 className="font-display text-4xl font-bold">Profile</h1>
      <form onSubmit={save} noValidate className="space-y-5 rounded-3xl border border-line bg-turf p-6">
        <div>
          <p className="text-sm text-mute">Email</p>
          <p className="mt-1">{me.data.email}</p>
        </div>
        <div>
          <label htmlFor="name" className="text-sm text-mute">Display name</label>
          <input id="name" {...register('name')} aria-invalid={!!errors.name} className="mt-1 w-full rounded-xl border border-line bg-pitch px-4 py-3 text-chalk" />
          {errors.name && <p role="alert" className="mt-1 text-sm text-wicket">{errors.name.message}</p>}
          <p className="mt-1 text-xs text-mute">Shown on the leaderboard and in chat.</p>
        </div>
        <button disabled={isSubmitting || !isDirty} className="rounded-full bg-lime px-6 py-3 font-semibold text-pitch disabled:opacity-40">
          {isSubmitting ? 'Saving…' : 'Save name'}
        </button>
      </form>
    </main>
  )
}

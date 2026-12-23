import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'
import { useToasts } from '../stores/toast'

const base = { email: z.string().email('Enter a valid email address'), password: z.string().min(8, 'Use at least 8 characters').max(72, 'Use 72 characters or fewer') }
const signupSchema = z.object({ ...base, name: z.string().trim().min(1, 'Enter your name').max(60, 'Use 60 characters or fewer') })
const loginSchema = z.object({ email: base.email, password: z.string().min(1, 'Enter your password') })
type Values = { email: string; password: string; name?: string }

export function AuthForm({ mode }: { mode: 'login' | 'signup' }) {
  const signup = mode === 'signup'
  const navigate = useNavigate()
  const login = useAuth((s) => s.login)
  const push = useToasts((s) => s.push)
  const [serverError, setServerError] = useState<string | null>(null)
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<Values>({
    resolver: zodResolver(signup ? signupSchema : loginSchema) as never,
  })

  const submit = handleSubmit(async (v) => {
    setServerError(null)
    try {
      const result = signup ? await api.signup({ email: v.email, password: v.password, name: v.name ?? '' }) : await api.login(v)
      login(result)
      push('success', signup ? `Welcome, ${result.user.name}.` : `Signed in as ${result.user.name}.`)
      navigate('/match')
    } catch (e) {
      setServerError(describeError(e))
    }
  })

  const field = 'mt-1 w-full rounded-xl border border-line bg-pitch px-4 py-3 text-chalk placeholder:text-mute'
  return (
    <main className="floodlit grid min-h-[calc(100vh-4rem)] place-items-center px-4 py-12">
      <form onSubmit={submit} noValidate className="w-full max-w-md space-y-5 rounded-3xl border border-line bg-turf p-8">
        <h1 className="font-display text-4xl font-bold">{signup ? 'Create your account' : 'Welcome back'}</h1>
        {signup && (
          <label className="block text-sm">Name
            <input {...register('name')} autoComplete="name" className={field} aria-invalid={!!errors.name} />
            {errors.name && <span role="alert" className="mt-1 block text-wicket">{errors.name.message}</span>}
          </label>
        )}
        <label className="block text-sm">Email
          <input {...register('email')} type="email" autoComplete="email" className={field} aria-invalid={!!errors.email} />
          {errors.email && <span role="alert" className="mt-1 block text-wicket">{errors.email.message}</span>}
        </label>
        <label className="block text-sm">Password
          <input {...register('password')} type="password" autoComplete={signup ? 'new-password' : 'current-password'} className={field} aria-invalid={!!errors.password} />
          {errors.password && <span role="alert" className="mt-1 block text-wicket">{errors.password.message}</span>}
        </label>
        {serverError && <p role="alert" className="rounded-xl border border-wicket px-4 py-3 text-sm">{serverError}</p>}
        <button disabled={isSubmitting} className="w-full rounded-full bg-lime py-3 font-semibold text-pitch hover:bg-lime-dim disabled:opacity-60">
          {isSubmitting ? 'Please wait' : signup ? 'Sign up' : 'Log in'}
        </button>
        <p className="text-center text-sm text-mute">
          {signup ? <>Already registered? <Link className="text-lime underline" to="/login">Log in</Link></> : <>New here? <Link className="text-lime underline" to="/signup">Create an account</Link></>}
        </p>
      </form>
    </main>
  )
}

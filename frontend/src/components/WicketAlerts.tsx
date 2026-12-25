import { useEffect, useState } from 'react'
import { api, describeError } from '../lib/api'
import { useAuth } from '../stores/auth'
import { useToasts } from '../stores/toast'

const supported = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window

function toBytes(base64url: string) {
  const text = atob(base64url.replace(/-/g, '+').replace(/_/g, '/'))
  return Uint8Array.from(text, (c) => c.charCodeAt(0))
}

/** Opt-in wicket notifications. Permission is only asked after the button is pressed. */
export function WicketAlerts() {
  const token = useAuth((s) => s.token)
  const push = useToasts((s) => s.push)
  const [on, setOn] = useState(false)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!supported) return
    void navigator.serviceWorker.getRegistration()
      .then((r) => r?.pushManager.getSubscription())
      .then((s) => setOn(Boolean(s)))
  }, [])

  if (!supported) return null

  async function toggle() {
    if (!token) return push('info', 'Log in to get wicket alerts.')
    setBusy(true)
    try {
      const registration = await navigator.serviceWorker.getRegistration()
      if (!registration) return push('error', 'Alerts work on the deployed site, not the development server.')
      const current = await registration.pushManager.getSubscription()
      if (on && current) {
        await api.unsubscribePush(current.endpoint)
        await current.unsubscribe()
        setOn(false)
        return
      }
      if (await Notification.requestPermission() !== 'granted') return push('info', 'Notifications are blocked in your browser.')
      const subscription = current ?? await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: toBytes(await api.pushKey()) })
      await api.subscribePush(subscription.endpoint)
      setOn(true)
      push('success', 'You will be told about wickets.')
    } catch (error) {
      push('error', describeError(error))
    } finally { setBusy(false) }
  }

  return (
    <button onClick={() => void toggle()} disabled={busy} aria-pressed={on}
      className="rounded-full border border-line px-4 py-2 text-sm hover:border-lime disabled:opacity-50">
      {on ? 'Wicket alerts on' : 'Get wicket alerts'}
    </button>
  )
}

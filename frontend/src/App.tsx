import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { lazy, Suspense } from 'react'
import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { Navbar } from './components/Navbar'
import { RequireAuth } from './components/RequireAuth'
import { Skeleton } from './components/Skeleton'
import { Toaster } from './components/Toaster'

const Landing = lazy(() => import('./pages/Landing'))
const Profile = lazy(() => import('./pages/Profile'))
const Admin = lazy(() => import('./pages/Admin'))
const FanPulse = lazy(() => import('./pages/FanPulse'))
const Login = lazy(() => import('./pages/Login'))
const Signup = lazy(() => import('./pages/Signup'))
const Match = lazy(() => import('./pages/Match'))
const Predictions = lazy(() => import('./pages/Predictions'))
const Leaderboard = lazy(() => import('./pages/Leaderboard'))
const Chat = lazy(() => import('./pages/Chat'))
const Analytics = lazy(() => import('./pages/Analytics'))
const Companion = lazy(() => import('./pages/Companion'))
const WhatIf = lazy(() => import('./pages/WhatIf'))
const NotFound = lazy(() => import('./pages/NotFound'))

const client = new QueryClient({ defaultOptions: { queries: { retry: 1, refetchOnWindowFocus: false, networkMode: 'offlineFirst' } } })

export default function App() {
  return (
    <QueryClientProvider client={client}>
      <BrowserRouter>
        <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:left-2 focus:top-2 focus:z-50 focus:rounded focus:bg-lime focus:px-3 focus:py-2 focus:text-pitch">Skip to content</a>
        <Navbar />
        <div id="main">
          <Suspense fallback={<div className="mx-auto max-w-6xl p-8"><Skeleton className="h-72" /></div>}>
            <Routes>
              <Route path="/" element={<Landing />} />
              <Route path="/login" element={<Login />} />
              <Route path="/signup" element={<Signup />} />
              <Route path="/match" element={<Match />} />
              <Route path="/pulse" element={<FanPulse />} />
              <Route path="/predictions" element={<RequireAuth><Predictions /></RequireAuth>} />
              <Route path="/leaderboard" element={<Leaderboard />} />
              <Route path="/chat" element={<Chat />} />
              <Route path="/analytics" element={<Analytics />} />
              <Route path="/companion" element={<RequireAuth><Companion /></RequireAuth>} />
              <Route path="/what-if" element={<RequireAuth><WhatIf /></RequireAuth>} />
              <Route path="/profile" element={<RequireAuth><Profile /></RequireAuth>} />
              <Route path="/admin" element={<RequireAuth><Admin /></RequireAuth>} />
              <Route path="*" element={<NotFound />} />
            </Routes>
          </Suspense>
        </div>
        <Toaster />
      </BrowserRouter>
    </QueryClientProvider>
  )
}

import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api, errorMessage, HttpError, type Account } from '../api'
import { Auth } from '../features/auth/Auth'
import { Rooms } from '../features/rooms/Rooms'
import './style.css'

type Session =
  | { state: 'loading' }
  | { state: 'unavailable'; reason: string }
  | { state: 'anonymous'; notice?: string }
  | { state: 'signed-in'; user: Account }

function App() {
  const [session, setSession] = useState<Session>({ state: 'loading' })

  async function restore(notice?: string) {
    setSession({ state: 'loading' })
    try {
      await api.refreshCsrf()
      const user = await api.me()
      setSession({ state: 'signed-in', user })
    } catch (error) {
      if (error instanceof HttpError && error.status === 401) {
        setSession({ state: 'anonymous', notice })
      } else {
        setSession({ state: 'unavailable', reason: errorMessage(error) })
      }
    }
  }

  useEffect(() => { void restore() }, [])

  switch (session.state) {
    case 'loading': return <main className="center" role="status">계정 확인 중…</main>
    case 'unavailable': return <main className="center">
      <p role="alert">{session.reason}</p>
      <button className="primary" onClick={() => void restore()}>다시 시도</button>
    </main>
    case 'anonymous': return <Auth notice={session.notice} restore={restore} />
    case 'signed-in': return <Rooms user={session.user} restore={restore}
      onUnavailable={reason => setSession({ state: 'unavailable', reason })} />
  }
}

createRoot(document.getElementById('root')!).render(<App />)

import { useEffect, useState, type FormEvent } from 'react'
import { api, errorMessage, HttpError, type Account, type Room } from '../../api'
import { Brand, ConversationArt, Icon } from '../../app/Art'

type Props = {
  user: Account
  restore: (notice?: string) => Promise<void>
  onUnavailable: (reason: string) => void
}

function Avatar({ name }: { name: string }) {
  return <span aria-hidden="true" className="avatar">{Array.from(name)[0]}</span>
}

function MyId({ id }: { id: string }) {
  const [copied, setCopied] = useState<'idle' | 'done' | 'failed'>('idle')

  useEffect(() => {
    if (copied !== 'idle') {
      const timer = window.setTimeout(() => setCopied('idle'), 3000)
      return () => window.clearTimeout(timer)
    }
  }, [copied])

  return <div className="identity">
    <div className="row">
      <span>내 공개 ID</span>
      <button className="link" onClick={async () => {
        try {
          await navigator.clipboard.writeText(id)
          setCopied('done')
        } catch {
          setCopied('failed')
        }
      }}>
        <Icon name={copied === 'done' ? 'done' : 'copy'} />
        <span aria-live="polite">{copied === 'done' ? '복사됨' : '복사'}</span>
      </button>
    </div>
    <code data-testid="my-id">{id}</code>
    {copied === 'failed' && <span role="status">ID를 선택해서 직접 복사해 주세요.</span>}
  </div>
}

export function Rooms({ user, restore, onUnavailable }: Props) {
  const [peer, setPeer] = useState('')
  const [rooms, setRooms] = useState<Room[]>()
  const [active, setActive] = useState<Room>()
  const [busy, setBusy] = useState<'list' | 'create' | 'detail' | 'logout'>()
  const [issue, setIssue] = useState('')

  function failure(error: unknown) {
    const status = error instanceof HttpError ? error.status : 0
    if (status === 401 || status === 403) {
      void restore('로그인 상태가 변경되었어요. 다시 로그인해 주세요.')
      return
    }
    if (status === 503) {
      onUnavailable(errorMessage(error))
      return
    }
    if (status === 400) setIssue('자신의 ID가 아닌 상대방의 공개 ID를 확인해 주세요.')
    else if (status === 404) setIssue('상대방 또는 대화방을 찾을 수 없어요.')
    else setIssue(errorMessage(error))
  }

  async function refresh() {
    setIssue('')
    setBusy('list')
    try {
      const updated = await api.rooms()
      setRooms(updated)
      setActive(current => updated.find(room => room.roomId === current?.roomId))
    } catch (error) {
      setRooms(undefined)
      setActive(undefined)
      failure(error)
    } finally {
      setBusy(undefined)
    }
  }

  useEffect(() => { void refresh() }, [])

  async function select(roomId?: string) {
    setIssue('')
    setActive(undefined)
    setBusy(roomId ? 'detail' : 'create')
    try {
      const id = roomId ?? (await api.open(peer.trim())).roomId
      const room = await api.room(id)
      setActive(room)
      if (!roomId) {
        setPeer('')
        setRooms(current => [room, ...(current ?? []).filter(r => r.roomId !== id)])
      }
    } catch (error) {
      failure(error)
    } finally {
      setBusy(undefined)
    }
  }

  function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (peer.trim() && !busy) void select()
  }

  async function logout() {
    setIssue('')
    setBusy('logout')
    try {
      await api.logout()
      await restore()
    } catch (error) {
      setActive(undefined)
      failure(error)
      setBusy(undefined)
    }
  }

  return <main className="workspace">
    <header className="row">
      <Brand />
      <div className="profile">
        <Avatar name={user.displayName} />
        <strong>{user.displayName}</strong>
        <button disabled={!!busy} className="quiet" onClick={logout}>
          <Icon name="logout" /> 로그아웃
        </button>
      </div>
    </header>
    <div className={active ? 'split selected' : 'split'}>
      <aside aria-label="개인 대화">
        <MyId id={user.userId} />
        <form onSubmit={create}>
          <label>상대방 공개 ID
            <input name="peerUserId" required autoComplete="off" placeholder="user-…" maxLength={41}
              value={peer} onChange={event => setPeer(event.target.value)} />
          </label>
          <button className="primary" type="submit" disabled={!!busy || !peer.trim()}>
            {busy === 'create' ? '여는 중…' : '대화 열기'} <Icon name="arrow" />
          </button>
        </form>
        {issue && <p role="alert">{issue}</p>}
        <div className="row heading">
          <h2>내 대화방 {rooms && <span>{rooms.length}</span>}</h2>
          <button className="quiet" aria-label="목록 새로고침" disabled={!!busy} onClick={refresh}>
            <Icon name="refresh" />
          </button>
        </div>
        {busy === 'list' ? <p role="status">불러오는 중…</p> :
          rooms?.length === 0 ? <p className="note">아직 대화방이 없어요.</p> :
          <nav aria-label="내 대화방">
            {rooms?.map(room =>
              <button key={room.roomId} disabled={!!busy} aria-current={active?.roomId === room.roomId}
                className="room" onClick={() => void select(room.roomId)}>
                <Avatar name={room.peerDisplayName} />
                <span>{room.peerDisplayName}<small>{room.peerUserId}</small></span>
              </button>)}
          </nav>}
      </aside>
      <section className="conversation" aria-label="대화방 상세">
        {active && <div className="room-header">
          <button className="quiet back" aria-label="목록으로" onClick={() => setActive(undefined)}>
            <Icon name="back" />
          </button>
          <Avatar name={active.peerDisplayName} />
          <div><h1>{active.peerDisplayName}</h1><code>{active.peerUserId}</code></div>
          <span className="tag"><Icon name="lock" />1:1</span>
        </div>}
        <div className="center" aria-live="polite">
          <ConversationArt />
          {active ? <>
            <h2>아직 메시지가 없어요.</h2>
            <p className="room-id">대화방 ID · <code data-testid="room-id">{active.roomId}</code></p>
          </> : busy === 'detail' || busy === 'create' ? <h2>대화방을 여는 중…</h2> : <>
            <h1>누구와 이야기할까요?</h1>
            <p>상대방의 공개 ID를 입력하거나<br/>목록에서 대화방을 선택해 주세요.</p>
          </>}
        </div>
      </section>
    </div>
  </main>
}

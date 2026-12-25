import { useState, type FormEvent } from 'react'
import { api, errorMessage, HttpError } from '../../api'
import { Brand, ConversationArt, Icon } from '../../app/Art'

type Props = { notice?: string; restore: (notice?: string) => Promise<void> }

export function Auth({ notice, restore }: Props) {
  const [signup, setSignup] = useState(false)
  const [busy, setBusy] = useState(false)
  const [alert, setAlert] = useState('')
  const [info, setInfo] = useState(notice)
  const [email, setEmail] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const password = String(form.get('password'))
    const displayName = String(form.get('displayName') ?? '').trim()
    setAlert('')
    setInfo(undefined)
    if (signup && !displayName) return setAlert('표시 이름을 입력해 주세요.')
    if (signup && new TextEncoder().encode(password).length > 72) {
      return setAlert('비밀번호는 72바이트까지 사용할 수 있어요.')
    }
    setBusy(true)
    try {
      if (signup) {
        await api.signup(email.trim(), password, displayName)
        setSignup(false)
        setInfo('가입했어요. 이메일과 비밀번호로 로그인해 주세요.')
      } else {
        await api.login(email.trim(), password)
        await restore()
      }
    } catch (error) {
      const status = error instanceof HttpError ? error.status : 0
      if (status === 403) return void restore(errorMessage(error))
      if (status === 401) setAlert('이메일 또는 비밀번호를 확인해 주세요.')
      else if (status === 409) setAlert('이 정보로 가입할 수 없어요. 계정 정보를 확인해 주세요.')
      else if (status === 400) setAlert('입력한 정보를 확인해 주세요.')
      else setAlert(errorMessage(error))
    } finally {
      setBusy(false)
    }
  }

  return <main className="auth">
    <section className="poster">
      <Brand />
      <div className="poster-content">
        <h2>우리 둘만의<br/>대화 공간.</h2>
        <ConversationArt />
      </div>
    </section>
    <section className="auth-form">
      <form onSubmit={submit}>
        <h1>{signup ? '계정 만들기' : '로그인'}</h1>
        <p>{signup ? '대화 상대에게 보여 줄 이름을 정해 주세요.' : '이메일로 내 대화방을 열어 보세요.'}</p>
        {info && <p role="status">{info}</p>}
        {signup && <label>표시 이름
          <input name="displayName" autoComplete="nickname" maxLength={30} placeholder="예: 민서" required />
        </label>}
        <label>이메일
          <input name="email" type="email" value={email} onChange={e => setEmail(e.target.value)}
            autoComplete="email" maxLength={254} placeholder="name@example.com" required />
        </label>
        <label>비밀번호
          <input key={signup ? 'new' : 'existing'} name="password" type="password" required
            autoComplete={signup ? 'new-password' : 'current-password'}
            minLength={signup ? 10 : undefined} maxLength={64} placeholder={signup ? '10~64자, 최대 72바이트' : '비밀번호 입력'} />
        </label>
        {alert && <p role="alert">{alert}</p>}
        <button type="submit" className="primary" disabled={busy}>
          {busy ? '확인 중…' : signup ? '회원가입' : '로그인'} <Icon name="arrow" />
        </button>
        <div className="switch">
          {signup ? '이미 계정이 있나요?' : '처음 오셨나요?'}
          <button type="button" className="link" disabled={busy}
            onClick={() => { setAlert(''); setInfo(undefined); setSignup(!signup) }}>
            {signup ? '로그인으로 돌아가기' : '회원가입'}
          </button>
        </div>
      </form>
    </section>
  </main>
}

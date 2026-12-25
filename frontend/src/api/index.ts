export type Account = { userId: string; displayName: string }
export type Room = { roomId: string; peerUserId: string; peerDisplayName: string }
type Csrf = { headerName: string; token: string }

export class HttpError extends Error {
  constructor(readonly status: number) {
    super('요청을 처리할 수 없습니다.')
  }
}

export function errorMessage(error: unknown) {
  if (error instanceof HttpError) {
    if (error.status === 403) return '세션이 변경되었어요. 다시 시도해 주세요.'
    if (error.status === 429) return '요청이 너무 많아요. 잠시 후 다시 시도해 주세요.'
    if (error.status === 503) return '지금은 서비스를 이용할 수 없어요. 잠시 후 다시 시도해 주세요.'
  }
  return '연결을 확인하고 다시 시도해 주세요.'
}

async function request(path: string, options?: RequestInit): Promise<Response> {
  const response = await fetch('/api' + path, {
    credentials: 'same-origin',
    cache: 'no-store',
    redirect: 'error',
    ...options,
  })
  if (!response.ok) throw new HttpError(response.status)
  return response
}

async function get<T>(path: string): Promise<T> {
  return (await request(path)).json()
}

// This page retains only the current CSRF proof. Session cookies stay in the browser.
let csrf: Csrf | undefined
function post(path: string, body?: object) {
  if (!csrf) throw new HttpError(403)
  const headers = new Headers({ [csrf.headerName]: csrf.token })
  const form = body instanceof URLSearchParams
  if (body && !form) headers.set('Content-Type', 'application/json')
  return request(path, { method: 'POST', headers, body: form ? body : JSON.stringify(body) })
}

export const api = {
  async refreshCsrf() {
    csrf = undefined
    csrf = await get<Csrf>('/auth/csrf')
  },
  signup: (email: string, password: string, displayName: string) =>
    post('/auth/signup', { email, password, displayName }),
  login: (email: string, password: string) =>
    post('/auth/login', new URLSearchParams({ email, password })),
  logout: () => post('/auth/logout'),
  me: () => get<Account>('/me'),
  rooms: () => get<Room[]>('/rooms'),
  async open(peerUserId: string): Promise<{ roomId: string }> {
    return (await post('/rooms/direct', { peerUserId })).json()
  },
  room: (id: string) => get<Room>('/rooms/' + encodeURIComponent(id)),
}

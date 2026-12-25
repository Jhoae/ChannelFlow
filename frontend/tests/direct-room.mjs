import { randomUUID } from 'node:crypto'
import { chromium } from 'playwright-core'

// Local, isolated test database only. The three accounts are created through the real UI.
const local = 'http://127.0.0.1:5173'
const button = (page, name) => page.getByRole('button', { name, exact: true })
let phase = 'Chrome'
let browser

function check(ok, message) {
  if (!ok) throw new Error(message)
}

async function submit(page, name, path) {
  const [response] = await Promise.all([
    page.waitForResponse(r => r.url() === local + path && r.request().method() === 'POST'),
    button(page, name).click(),
  ])
  return response.status()
}

async function signIn(displayName, mobile = false) {
  const page = await browser.newPage({ viewport: mobile ? { width: 390, height: 844 } : { width: 1280, height: 820 } })
  page.setDefaultTimeout(12000)
  const email = randomUUID() + '@example.test'
  const password = randomUUID()
  await page.goto(local)
  await button(page, '회원가입').click()
  await page.getByLabel('표시 이름').fill(displayName)
  await page.getByLabel('이메일').fill(email)
  await page.getByLabel('비밀번호').fill(password)
  check(await submit(page, '회원가입', '/api/auth/signup') === 201, 'signup')
  await button(page, '로그인').waitFor()
  await page.getByLabel('비밀번호').fill(password)
  check(await submit(page, '로그인', '/api/auth/login') === 204, 'login')
  await page.getByText('아직 대화방이 없어요.').waitFor()
  const id = await page.getByTestId('my-id').textContent()
  check(id?.startsWith('user-'), 'public user ID')
  return { page, id }
}

async function visibleRoom(page) {
  await page.getByText('아직 메시지가 없어요.').waitFor()
  const id = await page.getByTestId('room-id').textContent()
  check(id?.startsWith('dm-'), 'public room ID')
  check(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), 'horizontal overflow')
  return id
}

async function reopen(page, peer, expected) {
  await page.reload()
  const rooms = page.getByRole('navigation', { name: '내 대화방' }).getByRole('button')
  await rooms.first().waitFor()
  check(await rooms.count() === 1, 'room count')
  check((await rooms.first().textContent()).includes(peer.id), 'peer identity')
  await rooms.first().click()
  check(await visibleRoom(page) === expected, 'reopened room')
}

async function status(page, path) {
  return page.evaluate(async url => (await fetch(url, { redirect: 'manual' })).status, path)
}

try {
  browser = await chromium.launch({ channel: 'chrome' })
  phase = '가입·로그인·빈 목록'
  const a = await signIn('도윤')
  const b = await signIn('서윤', true)
  const c = await signIn('하린')
  console.log('PASS: 3 isolated contexts, signup 201, login 204, empty lists')
  phase = '동시 개설'
  await a.page.getByLabel('상대방 공개 ID').fill(b.id)
  await b.page.getByLabel('상대방 공개 ID').fill(a.id)
  const codes = await Promise.all([a, b].map(user => submit(user.page, '대화 열기', '/api/rooms/direct')))
  check(codes.sort().join() === '200,201', 'open statuses')
  const roomId = await visibleRoom(a.page)
  check(roomId === await visibleRoom(b.page), 'same room')
  console.log('PASS: direct 201 + 200, same public room ID, desktop + mobile')
  phase = '목록 재진입'
  await Promise.all([reopen(a.page, b, roomId), reopen(b.page, a, roomId)])
  if (process.argv.includes('--screenshot')) {
    await a.page.screenshot({
      path: 'build/s01-room.png',
      mask: [a.page.locator('code, .room small')],
      maskColor: '#bbb4d5',
    })
  }
  phase = '제3자 거절'
  check(await status(c.page, '/api/rooms/' + roomId) === 404, 'not a member')
  check(await c.page.evaluate(async () => (await (await fetch('/api/rooms')).json()).length === 0), 'private list')
  console.log('PASS: both reopened, C list empty and GET 404')
  phase = '로그아웃'
  check(await submit(a.page, '로그아웃', '/api/auth/logout') === 204, 'logout')
  await button(a.page, '로그인').waitFor()
  check(await a.page.getByTestId('my-id').count() === 0, 'cleared account')
  check(await status(a.page, '/api/me') === 401, 'session closed')
  check(await status(b.page, '/api/rooms/' + roomId) === 200, 'B still active')
  console.log('PASS: logout 204, A 401, B 200')
} catch {
  // Raw browser exceptions can include typed input, URLs and DOM snippets.
  console.error('FAIL: ' + phase)
  process.exitCode = 1
} finally {
  await browser?.close()
}

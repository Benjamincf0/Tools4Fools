// @vitest-environment happy-dom
import { createApp, nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

const mocks = vi.hoisted(() => ({
  auth: { account: null },
  apiFetch: vi.fn(),
  apiSend: vi.fn(),
  readJson: vi.fn(async (response) => {
    if (response.error) throw response.error
    return response.body
  }),
}))
vi.mock('../src/stores/auth', () => ({ useAuthStore: () => mocks.auth }))
vi.mock('../src/api', () => ({
  apiFetch: mocks.apiFetch, apiSend: mocks.apiSend, readJson: mocks.readJson,
}))
import ProfileView from '../src/views/ProfileView.vue'

let app
let root
const account = { id: 1, username: 'customer', email: 'customer@example.com', roles: ['Customer'] }
const flush = async () => { await new Promise((resolve) => setTimeout(resolve, 0)); await nextTick() }

beforeEach(async () => {
  vi.clearAllMocks()
  mocks.auth.account = null
  mocks.apiFetch.mockResolvedValue({ body: { ...account } })
  root = document.createElement('div')
  document.body.appendChild(root)
  app = createApp(ProfileView)
  const router = createRouter({ history: createMemoryHistory(), routes: [
    { path: '/', component: ProfileView },
    { path: '/login', component: ProfileView },
  ] })
  await router.push('/')
  await router.isReady()
  app.use(router)
  app.mount(root)
  await flush()
})
afterEach(() => { app.unmount(); root.remove() })

async function input(selector, value) {
  const field = root.querySelector(selector)
  field.value = value
  field.dispatchEvent(new Event('input', { bubbles: true }))
  await nextTick()
}
async function submit(index) {
  root.querySelectorAll('form')[index].dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }))
  await flush()
}

describe('profile session handling', () => {
  it('keeps the session and updates account details after an email change', async () => {
    mocks.apiSend.mockResolvedValue({ body: { ...account, email: 'new@example.com' } })
    await input('input[type="email"]', 'new@example.com')
    await submit(0)
    expect(mocks.auth.account.email).toBe('new@example.com')
    expect(root.textContent).toContain('Profile updated.')
  })
  it('requires the current password and clears the session after a username change', async () => {
    mocks.apiSend.mockResolvedValue({ body: { ...account, username: 'renamed' } })
    await input('input[autocomplete="username"]', 'renamed')
    await input('input[autocomplete="current-password"]', 'oldpassword')
    await submit(0)
    expect(mocks.apiSend).toHaveBeenCalledWith('/accounts/me', 'PATCH', {
      username: 'renamed', email: account.email, currentPassword: 'oldpassword',
    })
    expect(mocks.auth.account).toBeNull()
    expect(root.textContent).toContain('Please log in again with your new username')
  })
  it('clears the session after a successful password change', async () => {
    mocks.apiSend.mockResolvedValue({ body: null })
    await input('input[autocomplete="current-password"]', 'oldpassword')
    await input('input[autocomplete="new-password"]', 'newpassword')
    await submit(1)
    expect(mocks.apiSend).toHaveBeenCalledWith('/accounts/me/password', 'PATCH', {
      currentPassword: 'oldpassword', newPassword: 'newpassword',
    })
    expect(mocks.auth.account).toBeNull()
    expect(root.textContent).toContain('Password changed. Please log in again.')
  })
  it('clears the account and offers login when a session expires', async () => {
    mocks.apiSend.mockResolvedValue({ error: Object.assign(new Error('Session expired'), { status: 401 }) })
    await submit(0)
    expect(mocks.auth.account).toBeNull()
    expect(root.textContent).toContain('Session expired')
    expect(root.textContent).toContain('Log in')
    expect(root.querySelector('form')).toBeNull()
  })
})

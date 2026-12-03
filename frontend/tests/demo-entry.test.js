// @vitest-environment happy-dom
import { createApp, nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'

const mocks = vi.hoisted(() => ({ login: vi.fn(), apiGet: vi.fn() }))
vi.mock('../src/stores/auth', () => ({ useAuthStore: () => ({ login: mocks.login }) }))
vi.mock('../src/api', () => ({ apiGet: mocks.apiGet }))
import DemoEntryView from '../src/views/DemoEntryView.vue'

let app
let root
beforeEach(() => {
  vi.stubEnv('VITE_DEMO_RUN_ID', 'example')
  vi.clearAllMocks()
  mocks.login.mockResolvedValue(true)
  mocks.apiGet.mockResolvedValue([{ id: 7, name: 'Cordless drill', category: 'POWER_TOOLS' }])
})
afterEach(() => {
  app?.unmount()
  root?.remove()
  vi.unstubAllEnvs()
})

async function open(role) {
  root = document.createElement('div')
  document.body.appendChild(root)
  const router = createRouter({ history: createMemoryHistory(), routes: [
    { path: '/__demo/:role', component: DemoEntryView },
    { path: '/manager/discounts', name: 'manager-discounts', component: { template: '<div />' } },
    { path: '/employee/rentals', name: 'employee-rentals', component: { template: '<div />' } },
    { path: '/tools/:category/:id', name: 'tool-type', component: { template: '<div />' } },
  ] })
  await router.push(`/__demo/${role}`)
  await router.isReady()
  app = createApp(DemoEntryView)
  app.use(router)
  app.mount(root)
  await new Promise((resolve) => setTimeout(resolve, 0))
  await nextTick()
  return router.currentRoute.value
}

it('opens the manager discount page', async () => {
  expect((await open('manager')).name).toBe('manager-discounts')
  expect(mocks.login).toHaveBeenCalledWith('demo_manager', 'DemoPass321!')
})

it('opens the employee rentals page', async () => {
  expect((await open('employee')).name).toBe('employee-rentals')
  expect(mocks.login).toHaveBeenCalledWith('demo_employee', 'DemoPass321!')
})

it('opens the customer review section for the seeded tool', async () => {
  const route = await open('customer')
  expect(route.fullPath).toBe('/tools/power_tools/7#reviews-heading')
  expect(mocks.login).toHaveBeenCalledWith('demo_customer', 'DemoPass321!')
})

it('does not sign in an unknown role', async () => {
  await open('other')
  expect(mocks.login).not.toHaveBeenCalled()
  expect(root.textContent).toContain('only available in a local demo')
})

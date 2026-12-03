// @vitest-environment happy-dom
import { createApp, nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { afterEach, expect, it, vi } from 'vitest'

const api = vi.hoisted(() => ({ getRental: vi.fn(), recordCheckout: vi.fn(), processReturn: vi.fn() }))
vi.mock('../src/services/rentals', () => api)
import RentalConditionForm from '../src/components/rentals/RentalConditionForm.vue'

let app
let root
afterEach(() => { app?.unmount(); root?.remove() })

it('sends the repair flag when recording pickup', async () => {
  const today = new Date().toLocaleDateString('en-CA')
  api.getRental.mockResolvedValue({ status: 'AWAITING_PICKUP', startDate: today, endDate: today, tools: [{ id: 7, toolTypeName: 'Drill', serialNumber: '123', condition: 'GOOD' }] })
  api.recordCheckout.mockResolvedValue({})
  root = document.createElement('div')
  document.body.appendChild(root)
  const router = createRouter({ history: createMemoryHistory(), routes: [
    { path: '/rentals/:id/checkout', component: RentalConditionForm },
    { path: '/rentals/:id', name: 'employee-rental-details', component: { template: '<div />' } },
  ] })
  await router.push('/rentals/1/checkout')
  await router.isReady()
  app = createApp(RentalConditionForm, { mode: 'checkout' })
  app.use(router)
  app.mount(root)
  await new Promise((resolve) => setTimeout(resolve, 0))
  await nextTick()
  root.querySelector('form').dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }))
  await nextTick()
  expect(api.recordCheckout).toHaveBeenCalledWith('1', {
    datePickedUp: today,
    tools: [{ toolId: 7, condition: 'GOOD', notes: '', needsRepair: false }],
  })
})

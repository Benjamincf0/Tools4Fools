// @vitest-environment happy-dom
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, expect, it, vi } from 'vitest'

afterEach(() => {
  localStorage.clear()
  vi.unstubAllGlobals()
  vi.unstubAllEnvs()
  vi.resetModules()
})

it('keeps each demo cart and dates separate from normal and earlier runs', async () => {
  const items = new Map()
  vi.stubGlobal('localStorage', {
    getItem: (key) => items.get(key) ?? null,
    setItem: (key, value) => items.set(key, String(value)),
    clear: () => items.clear(),
  })
  const future = '2099-12-30'
  const entry = { toolTypeId: 1, quantity: 1, startDate: future, endDate: future, price: 20 }
  localStorage.setItem('cart:42', JSON.stringify([entry]))
  localStorage.setItem('rentalDates', JSON.stringify({ startDate: future, endDate: future }))
  localStorage.setItem('demo:old:cart:42', JSON.stringify([entry]))
  vi.stubEnv('VITE_DEMO_RUN_ID', 'new')
  vi.resetModules()
  const { useAuthStore } = await import('../src/stores/auth')
  const { useCartStore } = await import('../src/stores/cart')
  const { useRentalDatesStore } = await import('../src/stores/rentalDates')
  setActivePinia(createPinia())
  const auth = useAuthStore()
  auth.account = { id: 42, roles: ['Customer'] }
  const cart = useCartStore()
  const dates = useRentalDatesStore()
  expect(cart.entries).toEqual([])
  expect(dates.hasDates).toBe(false)
  cart.setEntry(entry)
  dates.setDates(future, future)
  expect(JSON.parse(localStorage.getItem('demo:new:cart:42'))).toEqual([entry])
  expect(JSON.parse(localStorage.getItem('demo:new:rentalDates')).startDate).toBe(future)
  expect(JSON.parse(localStorage.getItem('cart:42'))).toEqual([entry])
})

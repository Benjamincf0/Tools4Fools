// @vitest-environment happy-dom
import { createApp, nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { afterEach, describe, expect, it, vi } from 'vitest'

const mocks = vi.hoisted(() => ({
  auth: { account: null },
  getReviews: vi.fn(),
  getMyReview: vi.fn(),
  saveMyReview: vi.fn(),
  deleteMyReview: vi.fn(),
}))
vi.mock('../src/stores/auth', () => ({ useAuthStore: () => mocks.auth }))
vi.mock('../src/services/reviews', () => ({
  getReviews: mocks.getReviews,
  getMyReview: mocks.getMyReview,
  saveMyReview: mocks.saveMyReview,
  deleteMyReview: mocks.deleteMyReview,
}))
import ToolTypeReviews from '../src/components/reviews/ToolTypeReviews.vue'

const NOT_RENTED = "You can't leave a review without having rented this tool"
const summary = {
  averageRating: 4.5,
  count: 2,
  reviews: [
    { id: 2, rating: 5, comment: 'Great drill', date: '2026-11-02', authorUsername: 'sam' },
    { id: 1, rating: 4, comment: null, date: '2026-11-01', authorUsername: 'alex' },
  ],
}

let app
let root
const flush = async () => {
  await new Promise((resolve) => setTimeout(resolve, 0))
  await nextTick()
}

async function mount({ account = null, mine = null } = {}) {
  vi.clearAllMocks()
  mocks.auth.account = account
  mocks.getReviews.mockResolvedValue(summary)
  mocks.getMyReview.mockResolvedValue(mine)
  root = document.createElement('div')
  document.body.appendChild(root)
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/tools/power_tools/7')
  await router.isReady()
  app = createApp(ToolTypeReviews, { toolTypeId: 7 })
  app.use(router)
  app.mount(root)
  await flush()
}

afterEach(() => {
  app.unmount()
  root.remove()
})

const customer = { username: 'sam', roles: ['Customer'] }

describe('tool type reviews', () => {
  it('shows reviews and a log-in link when signed out', async () => {
    await mount()
    expect(root.textContent).toContain('4.5 out of 5 · 2 reviews')
    expect(root.textContent).toContain('Great drill')
    expect(root.querySelector('[aria-label="4.5 out of 5 stars"]')).not.toBeNull()
    const tomsStars = root.querySelectorAll('[aria-label="4 out of 5 stars"]')[0].textContent
    expect(tomsStars.replace(/\s/g, '')).toBe('★★★★☆')
    expect(root.textContent).toContain('to leave a review')
    expect(root.querySelector('form')).toBeNull()
    expect(mocks.getMyReview).not.toHaveBeenCalled()
  })

  it('disables reviewing with a tooltip for a customer who has not rented the tool', async () => {
    await mount({ account: customer, mine: { canReview: false, reason: NOT_RENTED, review: null } })
    const button = root.querySelector('button[type="submit"]')
    expect(button.disabled).toBe(true)
    expect(button.parentElement.getAttribute('title')).toBe(NOT_RENTED)
    expect(button.getAttribute('aria-describedby')).toBe('review-blocked')
    expect(root.querySelector('#review-blocked').textContent).toContain(NOT_RENTED)
    expect(root.querySelector('textarea').disabled).toBe(true)
  })

  it("fills the form with the customer's existing review", async () => {
    const review = {
      id: 2,
      rating: 5,
      comment: 'Great drill',
      date: '2026-11-02',
      authorUsername: 'sam',
    }
    await mount({ account: customer, mine: { canReview: true, reason: null, review } })
    expect(root.querySelector('#review-rating-5').checked).toBe(true)
    expect(root.querySelector('textarea').value).toBe('Great drill')
    expect(root.textContent).toContain('Update review')
    expect(root.textContent).toContain('Delete review')
  })

  it('saves a new review and reloads the list', async () => {
    await mount({ account: customer, mine: { canReview: true, reason: null, review: null } })
    mocks.saveMyReview.mockResolvedValue({ id: 3, rating: 4, comment: 'Nice', date: '2026-12-02' })
    root.querySelector('#review-rating-4').click()
    const textarea = root.querySelector('textarea')
    textarea.value = 'Nice'
    textarea.dispatchEvent(new Event('input'))
    root.querySelector('form').dispatchEvent(new Event('submit', { cancelable: true }))
    await flush()
    expect(mocks.saveMyReview).toHaveBeenCalledWith(7, { rating: 4, comment: 'Nice' })
    expect(mocks.getReviews).toHaveBeenCalledTimes(2)
    expect(root.textContent).toContain('Your review was posted.')
  })
})

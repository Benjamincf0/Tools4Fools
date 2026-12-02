import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { formatDateRange, today } from '../utils/dates'

const demoPrefix = import.meta.env.VITE_DEMO_RUN_ID ? `demo:${import.meta.env.VITE_DEMO_RUN_ID}:` : ''
const STORAGE_KEY = `${demoPrefix}rentalDates`

// The saved dates, or null if there are none, they are unreadable, or the rental would start in the past.
function readSavedDates() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY))
    // yyyy-MM-dd strings sort in date order.
    if (saved?.startDate >= today() && saved.endDate >= saved.startDate) return saved
  } catch {
    // Storage is blocked or holds something else: start without dates.
  }
  return null
}

// The rental dates chosen on the tools pages, as yyyy-MM-dd. Kept in the browser's localStorage, so they
// are still there after closing and reopening the site, with or without an account.
export const useRentalDatesStore = defineStore('rentalDates', () => {
  const saved = readSavedDates()
  const startDate = ref(saved?.startDate ?? '')
  const endDate = ref(saved?.endDate ?? '')

  const hasDates = computed(() => Boolean(startDate.value && endDate.value))
  // e.g. "12/1/2026 - 12/4/2026", or '' before dates are chosen
  const label = computed(() =>
    hasDates.value ? formatDateRange(startDate.value, endDate.value) : '',
  )

  function setDates(start, end) {
    startDate.value = start
    endDate.value = end
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ startDate: start, endDate: end }))
    } catch {
      // Storage is blocked: the dates still work until the page is closed.
    }
  }

  return { startDate, endDate, hasDates, label, setDates }
})

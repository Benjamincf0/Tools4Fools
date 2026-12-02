import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { today } from '../utils/dates'
import { useAuthStore } from './auth'

const demoPrefix = import.meta.env.VITE_DEMO_RUN_ID ? `demo:${import.meta.env.VITE_DEMO_RUN_ID}:` : ''
const storageKey = (accountId) => `${demoPrefix}cart:${accountId}`

// The account's saved entries, without rentals that would now start in the past.
function readCart(accountId) {
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey(accountId)))
    if (Array.isArray(saved)) return saved.filter((entry) => entry.startDate >= today())
  } catch {
    // Storage is blocked or holds something else: start with an empty cart.
  }
  return []
}

function isSameRental(entry, toolTypeId, startDate, endDate) {
  return (
    entry.toolTypeId === toolTypeId && entry.startDate === startDate && entry.endDate === endDate
  )
}

// The tools the logged-in customer or employee wants to rent. Kept in the browser's localStorage under the
// account's ID, so it is still there after logging back in and is never shown to another account.
export const useCartStore = defineStore('cart', () => {
  const auth = useAuthStore()

  // Same rule as the backend's rentals: a manager needs one of these roles too.
  const canUse = computed(() => auth.hasRole('Customer') || auth.hasRole('Employee'))
  const accountId = computed(() => (canUse.value ? auth.account.id : null))

  // [{toolTypeId, quantity, startDate, endDate, price}], where price is the amount last quoted for the entry.
  const entries = ref([])

  // Switches carts on login and logout. sync, so one account's entries are never saved under another's ID.
  watch(
    accountId,
    (id) => {
      entries.value = id === null ? [] : readCart(id)
    },
    { immediate: true, flush: 'sync' },
  )

  // Follows changes made to this cart in another tab.
  window.addEventListener('storage', (event) => {
    if (accountId.value !== null && event.key === storageKey(accountId.value)) {
      entries.value = readCart(accountId.value)
    }
  })

  function save(newEntries) {
    if (accountId.value === null) return
    entries.value = newEntries
    try {
      localStorage.setItem(storageKey(accountId.value), JSON.stringify(newEntries))
    } catch {
      // Storage is blocked: the cart still works until the page is closed.
    }
  }

  function find(toolTypeId, startDate, endDate) {
    return entries.value.find((entry) => isSameRental(entry, toolTypeId, startDate, endDate))
  }

  // Adds the entry, or replaces the one for the same tool type and dates.
  function setEntry(newEntry) {
    const { toolTypeId, startDate, endDate } = newEntry
    if (!find(toolTypeId, startDate, endDate)) {
      save([...entries.value, newEntry])
      return
    }
    save(
      entries.value.map((entry) =>
        isSameRental(entry, toolTypeId, startDate, endDate) ? newEntry : entry,
      ),
    )
  }

  function remove({ toolTypeId, startDate, endDate }) {
    save(entries.value.filter((entry) => !isSameRental(entry, toolTypeId, startDate, endDate)))
  }

  // How many tools of this type are already in the cart for dates that share a day with these.
  // Pass a list to count only some of the entries.
  function quantityDuring(toolTypeId, startDate, endDate, among = entries.value) {
    return among
      .filter(
        (entry) =>
          entry.toolTypeId === toolTypeId &&
          entry.startDate <= endDate &&
          entry.endDate >= startDate,
      )
      .reduce((total, entry) => total + entry.quantity, 0)
  }

  return { canUse, entries, find, setEntry, remove, quantityDuring }
})

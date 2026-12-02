<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import ErrorMessage from '../components/common/ErrorMessage.vue'
import { createRental, getQuote, hasRequiredCertificate } from '../services/rentals'
import { categorySlug, getToolTypes, isToolTypeAvailable } from '../services/tools'
import { useCartStore } from '../stores/cart'
import { formatDateRange, today } from '../utils/dates'

const cart = useCartStore()

const toolTypes = ref([]) // the cart only stores tool type IDs, so this has their names
const loading = ref(true)
const checkingOut = ref(false)
const errors = ref([])
const notices = ref([]) // what the last check changed in the cart
const receipts = ref([]) // what the last checkout rented: [{rentalId, name, quantity, dates, amount}]
const messageArea = ref(null) // wraps the messages, to scroll them into view

const rows = computed(() =>
  cart.entries.map((entry) => ({
    entry,
    key: `${entry.toolTypeId}-${entry.startDate}-${entry.endDate}`,
    toolType: findToolType(entry),
  })),
)

const total = computed(() => cart.entries.reduce((sum, entry) => sum + entry.price, 0))
const totalCharged = computed(() => receipts.value.reduce((sum, { amount }) => sum + amount, 0))

function findToolType(entry) {
  return toolTypes.value.find((toolType) => toolType.id === entry.toolTypeId)
}

function nameOf(entry) {
  return findToolType(entry)?.name ?? `Tool #${entry.toolTypeId}`
}

// False if the entry was removed or changed, e.g. in another tab, while a request was loading.
function isCurrent({ toolTypeId, quantity, startDate, endDate }) {
  return cart.find(toolTypeId, startDate, endDate)?.quantity === quantity
}

// kept: the entries already checked. They are rented first, so their tools aren't free for this one.
async function isAvailable(entry, kept) {
  const { toolTypeId, quantity, startDate, endDate } = entry
  if (!findToolType(entry) || startDate < today()) return false
  const needed = quantity + cart.quantityDuring(toolTypeId, startDate, endDate, kept)
  return isToolTypeAvailable(toolTypeId, startDate, endDate, needed)
}

async function refreshPrice(entry) {
  const { toolTypeId, quantity, startDate, endDate } = entry
  const { amount } = await getQuote({ toolTypeId, quantity, startDate, endDate })
  if (amount === entry.price || !isCurrent(entry)) return
  cart.setEntry({ ...entry, price: amount })
  notices.value.push(
    `The price of an item in your cart (${nameOf(entry)}) has changed from ` +
      `$${entry.price.toFixed(2)} to $${amount.toFixed(2)}.`,
  )
}

// Removes the entry if it is no longer available, otherwise updates its price. Returns whether it was kept.
async function checkEntry(entry, kept) {
  if (!(await isAvailable(entry, kept))) {
    if (isCurrent(entry)) {
      cart.remove(entry)
      const dates = formatDateRange(entry.startDate, entry.endDate)
      notices.value.push(
        `An item in your cart (${nameOf(entry)}, ${dates}) is no longer available and has been removed.`,
      )
    }
    return false
  }
  // Checked before adding to the cart too, but a manager can start requiring a certificate afterwards.
  if (
    findToolType(entry).requiresCertification &&
    !(await hasRequiredCertificate(entry.toolTypeId))
  ) {
    errors.value.push(
      `A certificate is now required to rent ${nameOf(entry)}. Remove it from your cart to check out.`,
    )
  }
  await refreshPrice(entry)
  return true
}

// Checks every entry again, since tools, rates and discounts can change after a tool is added. Returns true
// if nothing changed. One at a time and in order, so of two entries that need the same tools the first is kept.
async function checkCart() {
  errors.value = []
  notices.value = []
  try {
    toolTypes.value = await getToolTypes()
  } catch (error) {
    errors.value = error.messages ?? [error.message]
    return false
  }

  const kept = []
  for (const entry of [...cart.entries]) {
    try {
      if (await checkEntry(entry, kept)) kept.push(entry)
    } catch (error) {
      // A failed request doesn't mean the tool is gone, so the entry stays.
      kept.push(entry)
      errors.value.push(...(error.messages ?? [error.message]))
    }
  }
  errors.value = [...new Set(errors.value)]
  return !errors.value.length && !notices.value.length
}

// Each entry is its own rental and payment. It leaves the cart as soon as it is paid for, so checking out
// again after a failure never charges for it twice.
async function rentEntries() {
  for (const entry of [...cart.entries]) {
    try {
      const { rentalId, amount } = await createRental(entry)
      cart.remove(entry)
      receipts.value.push({
        rentalId,
        name: nameOf(entry),
        quantity: entry.quantity,
        dates: formatDateRange(entry.startDate, entry.endDate),
        amount,
      })
    } catch (error) {
      // A 4xx answer means the backend refused. Anything else, e.g. a lost connection, can hide a success.
      const refused = error.status >= 400 && error.status < 500
      errors.value = [
        ...(error.messages ?? [error.message]),
        refused
          ? `${nameOf(entry)} was not rented. You have not been charged for the items still in your cart.`
          : `We could not confirm whether ${nameOf(entry)} was rented. Please contact the store before trying again.`,
      ]
      return
    }
  }
}

async function checkOut() {
  checkingOut.value = true
  receipts.value = []
  try {
    if (await checkCart()) await rentEntries()
  } finally {
    checkingOut.value = false
  }
  // The messages are above the table, so they can be scrolled out of view.
  await nextTick()
  messageArea.value?.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
}

onMounted(async () => {
  await checkCart()
  loading.value = false
})
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Cart</h1>
      </div>
    </header>

    <div ref="messageArea">
      <div v-if="receipts.length" class="message message-success" role="status">
        <p>Payment successful. You were charged ${{ totalCharged.toFixed(2) }}.</p>
        <ul>
          <li v-for="receipt in receipts" :key="receipt.rentalId">
            Rental #{{ receipt.rentalId }}: {{ receipt.quantity }} × {{ receipt.name }},
            {{ receipt.dates }} (${{ receipt.amount.toFixed(2) }})
          </li>
        </ul>
      </div>
      <div v-if="notices.length && !loading" class="message message-warning" role="status">
        <p v-for="(notice, index) in notices" :key="index">{{ notice }}</p>
        <p v-if="rows.length">Please review your cart before checking out.</p>
      </div>
      <ErrorMessage :messages="errors" />
    </div>

    <p v-if="loading" class="muted" role="status">Loading cart…</p>

    <p v-else-if="!rows.length" class="empty-state">Your cart is empty.</p>

    <section v-else class="card">
      <div class="table-wrapper">
        <table class="data-table">
          <thead>
            <tr>
              <th scope="col">Tool</th>
              <th scope="col">Dates</th>
              <th scope="col">Quantity</th>
              <th scope="col">Price</th>
              <th scope="col"><span class="visually-hidden">Actions</span></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="{ entry, key, toolType } in rows" :key="key">
              <td>
                <RouterLink
                  v-if="toolType"
                  :to="{
                    name: 'tool-type',
                    params: { category: categorySlug(toolType.category), id: toolType.id },
                  }"
                >
                  {{ toolType.name }}
                </RouterLink>
                <template v-else>Tool #{{ entry.toolTypeId }} (details unavailable)</template>
              </td>
              <td>{{ formatDateRange(entry.startDate, entry.endDate) }}</td>
              <td>{{ entry.quantity }}</td>
              <td>${{ entry.price.toFixed(2) }}</td>
              <td>
                <button
                  type="button"
                  class="button button-danger button-small"
                  :disabled="checkingOut"
                  @click="cart.remove(entry)"
                >
                  Remove<span class="visually-hidden">
                    {{ toolType?.name ?? `tool ${entry.toolTypeId}` }}</span
                  >
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="checkout">
        <p class="total"><strong>Total:</strong> ${{ total.toFixed(2) }}</p>
        <button type="button" class="button" :disabled="checkingOut" @click="checkOut">
          {{ checkingOut ? 'Checking out…' : 'Checkout' }}
        </button>
      </div>
    </section>
  </main>
</template>

<style scoped>
.message ul {
  margin: 0.35rem 0 0;
  padding-left: 1.25rem;
}

.checkout {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.75rem;
  margin-top: 1rem;
}

.total {
  font-size: 1.1rem;
}
</style>

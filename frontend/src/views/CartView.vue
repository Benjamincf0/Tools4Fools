<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import ErrorMessage from '../components/common/ErrorMessage.vue'
import { getQuote } from '../services/rentals'
import { categorySlug, getToolTypes } from '../services/tools'
import { useCartStore } from '../stores/cart'
import { formatDateRange } from '../utils/dates'

const cart = useCartStore()

const toolTypes = ref([]) // the cart only stores tool type IDs, so this has their names
const loading = ref(true)
const errors = ref([])

const rows = computed(() =>
  cart.entries.map((entry) => ({
    entry,
    key: `${entry.toolTypeId}-${entry.startDate}-${entry.endDate}`,
    toolType: toolTypes.value.find((toolType) => toolType.id === entry.toolTypeId),
  })),
)

const total = computed(() => cart.entries.reduce((sum, entry) => sum + entry.price, 0))

// Rates and discounts can change after a tool is added, so every price is quoted again.
async function refreshPrice(entry) {
  const { toolTypeId, quantity, startDate, endDate } = entry
  const { amount } = await getQuote({ toolTypeId, quantity, startDate, endDate })
  // Skip it if it was removed or changed while the quote was loading.
  if (cart.find(toolTypeId, startDate, endDate)?.quantity === quantity) {
    cart.setEntry({ ...entry, price: amount })
  }
}

async function loadCart() {
  try {
    toolTypes.value = await getToolTypes()
    // A deleted tool type has no price any more; its row says so instead.
    const current = rows.value.filter((row) => row.toolType).map((row) => row.entry)
    const results = await Promise.allSettled(current.map(refreshPrice))
    const failed = results.filter((result) => result.status === 'rejected')
    errors.value = [
      ...new Set(failed.flatMap(({ reason }) => reason.messages ?? [reason.message])),
    ]
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

onMounted(loadCart)
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Cart</h1>
      </div>
    </header>

    <ErrorMessage :messages="errors" />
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
      <p class="total"><strong>Total:</strong> ${{ total.toFixed(2) }}</p>
    </section>
  </main>
</template>

<style scoped>
.total {
  margin-top: 1rem;
  font-size: 1.1rem;
  text-align: right;
}
</style>

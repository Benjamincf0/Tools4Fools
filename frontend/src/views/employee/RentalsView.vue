<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import RentalStatusBadge from '../../components/rentals/RentalStatusBadge.vue'
import { listRentals } from '../../services/rentals'
import { formatDate } from '../../utils/dates'

const TABS = [
  { status: 'AWAITING_PICKUP', label: 'Awaiting pickup' },
  { status: 'CHECKED_OUT', label: 'Checked out' },
]

const route = useRoute()
const router = useRouter()

const rentals = ref([])
const loading = ref(false)
const errors = ref([])
const search = ref('')

// The selected tab lives in the URL (?status=...), so reloads and the back button keep it.
const activeStatus = computed(() =>
  TABS.some((tab) => tab.status === route.query.status) ? route.query.status : 'AWAITING_PICKUP',
)

function selectTab(status) {
  router.replace({ query: { ...route.query, status } })
}

function countFor(status) {
  return rentals.value.filter((rental) => rental.status === status).length
}

// Matches the rental number or the customer's username.
const visibleRentals = computed(() => {
  const term = search.value.trim().toLowerCase().replace(/^#/, '')
  return rentals.value.filter(
    (rental) =>
      rental.status === activeStatus.value &&
      (!term ||
        String(rental.id) === term ||
        (rental.customerUsername ?? '').toLowerCase().includes(term)),
  )
})

const caption = computed(() => {
  const count = visibleRentals.value.length
  const order =
    activeStatus.value === 'AWAITING_PICKUP'
      ? 'awaiting pickup, earliest start first'
      : 'checked out, due back soonest first'
  return `${count} ${count === 1 ? 'rental' : 'rentals'} ${order}`
})

const emptyText = computed(() => {
  if (search.value.trim()) return 'No rentals match your search.'
  return activeStatus.value === 'AWAITING_PICKUP'
    ? 'No rentals are waiting for pickup.'
    : 'No rentals are checked out.'
})

// One request loads both tabs, so the counts are always up to date.
async function loadRentals() {
  loading.value = true
  errors.value = []
  try {
    rentals.value = await listRentals()
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

onMounted(loadRentals)
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Rentals</h1>
        <p>Hand out tools for rentals awaiting pickup and take back tools that are checked out.</p>
      </div>
      <button type="button" class="button button-secondary" :disabled="loading" @click="loadRentals">
        {{ loading ? 'Refreshing…' : 'Refresh' }}
      </button>
    </header>

    <section class="card">
      <div class="toolbar">
        <div class="tabs" role="tablist" aria-label="Rental status">
          <button
            v-for="tab in TABS"
            :id="`tab-${tab.status}`"
            :key="tab.status"
            type="button"
            role="tab"
            class="tab"
            :aria-selected="activeStatus === tab.status"
            aria-controls="rentals-panel"
            @click="selectTab(tab.status)"
          >
            {{ tab.label }} <span class="tab-count">{{ countFor(tab.status) }}</span>
          </button>
        </div>

        <div class="search">
          <label for="rental-search">Search</label>
          <input
            id="rental-search"
            v-model="search"
            type="search"
            placeholder="Rental # or customer"
            autocomplete="off"
          />
        </div>
      </div>

      <ErrorMessage :messages="errors" />

      <div id="rentals-panel" role="tabpanel" :aria-labelledby="`tab-${activeStatus}`">
        <p v-if="loading && !rentals.length" class="muted" role="status">Loading rentals…</p>

        <p v-else-if="!visibleRentals.length && !errors.length" class="muted">{{ emptyText }}</p>

        <div v-else-if="visibleRentals.length" class="table-wrapper">
          <table class="data-table">
            <caption>{{ caption }}</caption>
            <thead>
              <tr>
                <th scope="col">Rental</th>
                <th scope="col">Customer</th>
                <th scope="col">Start</th>
                <th scope="col">End</th>
                <th v-if="activeStatus === 'CHECKED_OUT'" scope="col">Picked up</th>
                <th scope="col">Tools</th>
                <th scope="col">Status</th>
                <th scope="col"><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="rental in visibleRentals" :key="rental.id">
                <th scope="row">#{{ rental.id }}</th>
                <td>{{ rental.customerUsername ?? '—' }}</td>
                <td>{{ formatDate(rental.startDate) }}</td>
                <td>{{ formatDate(rental.endDate) }}</td>
                <td v-if="activeStatus === 'CHECKED_OUT'">{{ formatDate(rental.datePickedUp) }}</td>
                <td>{{ rental.tools.length }}</td>
                <td><RentalStatusBadge :status="rental.status" /></td>
                <td>
                  <div class="actions">
                    <RouterLink
                      class="button button-secondary button-small"
                      :to="{ name: 'employee-rental-details', params: { id: rental.id } }"
                    >
                      Details<span class="visually-hidden"> for rental {{ rental.id }}</span>
                    </RouterLink>
                    <RouterLink
                      v-if="rental.status === 'AWAITING_PICKUP'"
                      class="button button-small"
                      :to="{ name: 'employee-rental-checkout', params: { id: rental.id } }"
                    >
                      Record checkout<span class="visually-hidden"> for rental {{ rental.id }}</span>
                    </RouterLink>
                    <RouterLink
                      v-else
                      class="button button-small"
                      :to="{ name: 'employee-rental-return', params: { id: rental.id } }"
                    >
                      Process return<span class="visually-hidden"> for rental {{ rental.id }}</span>
                    </RouterLink>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1rem;
}

.tabs {
  display: flex;
  gap: 0.25rem;
  border-bottom: 1px solid var(--color-border);
}

.tab {
  padding: 0.6rem 1rem;
  border: 0;
  border-bottom: 3px solid transparent;
  background: none;
  color: var(--color-text-muted);
  font: inherit;
  font-weight: 600;
  cursor: pointer;
}

.tab[aria-selected='true'] {
  border-bottom-color: var(--color-primary);
  color: var(--color-primary);
}

.tab-count {
  display: inline-block;
  min-width: 1.6rem;
  margin-left: 0.35rem;
  padding: 0 0.4rem;
  border-radius: 999px;
  background: var(--color-background);
  color: var(--color-text);
  font-size: 0.85rem;
}

.search label {
  display: block;
  margin-bottom: 0.25rem;
  font-weight: 600;
}

.search input {
  width: 16rem;
  padding: 0.5rem 0.6rem;
  border: 1px solid var(--color-input-border);
  border-radius: 6px;
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
}

.search input::placeholder {
  color: var(--color-text-muted);
}
</style>

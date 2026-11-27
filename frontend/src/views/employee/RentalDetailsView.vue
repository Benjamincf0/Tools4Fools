<script setup>
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import RentalStatusBadge from '../../components/rentals/RentalStatusBadge.vue'
import { useRental } from '../../composables/useRental'
import { formatDate } from '../../utils/dates'

const route = useRoute()
const rentalId = route.params.id
const { rental, loading, loadErrors } = useRental(rentalId)

// Set by the checkout and return pages when they redirect here after saving.
const successMessage = computed(() => {
  if (route.query.done === 'checkout') return 'Checkout recorded. The tools are now with the customer.'
  if (route.query.done === 'return') return 'Return processed. The tools are waiting for inspection or repair.'
  return ''
})

const toolStatusLabels = {
  IN_CIRCULATION: 'In circulation',
  AWAITING_INSPECTION: 'Awaiting inspection',
  UNDER_REPAIR: 'Under repair',
  REMOVED: 'Removed',
}

function titleCase(value) {
  return value ? value.charAt(0) + value.slice(1).toLowerCase() : '—'
}
</script>

<template>
  <main class="page">
    <RouterLink class="back-link" :to="{ name: 'employee-rentals', query: rental ? { status: rental.status } : {} }">
      ← Back to rentals
    </RouterLink>

    <p v-if="successMessage" class="message message-success" role="status">{{ successMessage }}</p>
    <ErrorMessage :messages="loadErrors" />
    <p v-if="loading" class="muted" role="status">Loading rental…</p>

    <template v-if="rental">
      <header class="page-header">
        <div>
          <h1>Rental #{{ rental.id }}</h1>
          <p>Customer: {{ rental.customerUsername ?? 'not recorded' }}</p>
        </div>
        <RouterLink
          v-if="rental.status === 'AWAITING_PICKUP'"
          class="button"
          :to="{ name: 'employee-rental-checkout', params: { id: rental.id } }"
        >
          Record checkout
        </RouterLink>
        <RouterLink
          v-else-if="rental.status === 'CHECKED_OUT'"
          class="button"
          :to="{ name: 'employee-rental-return', params: { id: rental.id } }"
        >
          Process return
        </RouterLink>
      </header>

      <section class="card" aria-labelledby="rental-summary-heading">
        <h2 id="rental-summary-heading">Summary</h2>
        <dl class="summary">
          <div>
            <dt>Status</dt>
            <dd><RentalStatusBadge :status="rental.status" /></dd>
          </div>
          <div>
            <dt>Start date</dt>
            <dd>{{ formatDate(rental.startDate) }}</dd>
          </div>
          <div>
            <dt>End date</dt>
            <dd>{{ formatDate(rental.endDate) }}</dd>
          </div>
          <div>
            <dt>Picked up</dt>
            <dd>{{ formatDate(rental.datePickedUp) }}</dd>
          </div>
          <div>
            <dt>Returned</dt>
            <dd>{{ formatDate(rental.dateReturned) }}</dd>
          </div>
        </dl>
      </section>

      <section class="card" aria-labelledby="rental-tools-heading">
        <h2 id="rental-tools-heading">Reserved tools</h2>
        <div class="table-wrapper">
          <table class="data-table">
            <caption>
              Current status and condition of each tool in this rental
            </caption>
            <thead>
              <tr>
                <th scope="col">Tool</th>
                <th scope="col">Serial number</th>
                <th scope="col">Status</th>
                <th scope="col">Condition</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="tool in rental.tools" :key="tool.id">
                <th scope="row">{{ tool.toolTypeName }}</th>
                <td>{{ tool.serialNumber }}</td>
                <td>{{ toolStatusLabels[tool.status] ?? tool.status }}</td>
                <td>{{ titleCase(tool.condition) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </main>
</template>

<style scoped>
.card h2 {
  margin-bottom: 1rem;
  font-size: 1.2rem;
}

.summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr));
  gap: 1rem;
  margin: 0;
}

.summary dt {
  color: var(--color-text-muted);
  font-size: 0.9rem;
}

.summary dd {
  margin: 0.2rem 0 0;
  font-weight: 600;
}
</style>

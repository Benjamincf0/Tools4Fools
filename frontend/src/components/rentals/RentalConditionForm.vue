<script setup>
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ErrorMessage from '../common/ErrorMessage.vue'
import ToolConditionFields from './ToolConditionFields.vue'
import { useRental } from '../../composables/useRental'
import { processReturn, recordCheckout } from '../../services/rentals'
import { formatDate, today } from '../../utils/dates'

// The checkout and return pages are the same form: a date plus a condition entry per reserved tool.
const props = defineProps({
  mode: { type: String, required: true, validator: (value) => ['checkout', 'return'].includes(value) },
})

const MODES = {
  checkout: {
    title: 'Record checkout',
    intro: 'Record the condition of each tool as the customer picks it up.',
    dateLabel: 'Pickup date',
    requiredStatus: 'AWAITING_PICKUP',
    wrongStatus: 'This rental has already been picked up, so its checkout cannot be recorded again.',
    submitLabel: 'Record checkout',
    savingLabel: 'Recording…',
  },
  return: {
    title: 'Process return',
    intro: 'Record the condition of every tool the customer brings back. Tools needing repair go to repair; the rest wait for inspection.',
    dateLabel: 'Return date',
    requiredStatus: 'CHECKED_OUT',
    wrongStatus: 'Only rentals that are checked out can be returned.',
    submitLabel: 'Process return',
    savingLabel: 'Processing…',
  },
}

const route = useRoute()
const router = useRouter()
const config = MODES[props.mode]
const isReturn = props.mode === 'return'
const rentalId = route.params.id
const { rental, loading, loadErrors } = useRental(rentalId)

const date = ref(today())
const entries = ref([])
const errors = ref([])
const saving = ref(false)

// Start every tool at its last recorded condition so the employee only changes what differs.
watch(rental, (loaded) => {
  entries.value = (loaded?.tools ?? []).map((tool) => ({
    toolId: tool.id,
    condition: tool.condition ?? 'GOOD',
    notes: '',
    needsRepair: false,
  }))
})

const canSubmit = computed(() => rental.value?.status === config.requiredStatus)

// Date limits that match the backend's rules.
const minDate = computed(() => (isReturn ? rental.value?.datePickedUp : rental.value?.startDate))
const maxDate = computed(() => {
  const end = rental.value?.endDate
  return !isReturn && end && end < today() ? end : today()
})

// Same checks as the backend, so most mistakes are caught before sending. The backend still validates.
function validate() {
  const problems = []
  if (!date.value) {
    problems.push(`${config.dateLabel} is required.`)
  } else {
    if (minDate.value && date.value < minDate.value) {
      problems.push(`${config.dateLabel} cannot be before ${formatDate(minDate.value)}.`)
    }
    if (date.value > today()) problems.push(`${config.dateLabel} cannot be in the future.`)
    if (!isReturn && date.value > rental.value.endDate) {
      problems.push(`${config.dateLabel} cannot be after the rental end date.`)
    }
  }
  if (isReturn) {
    rental.value.tools.forEach((tool, index) => {
      const entry = entries.value[index]
      if (entry.needsRepair && !entry.notes.trim()) {
        problems.push(`Enter a repair reason for ${tool.toolTypeName} (serial ${tool.serialNumber}).`)
      }
    })
  }
  return problems
}

function requestBody() {
  const tools = entries.value.map(({ toolId, condition, notes, needsRepair }) =>
    isReturn ? { toolId, condition, notes: notes.trim(), needsRepair } : { toolId, condition, notes: notes.trim() },
  )
  return isReturn ? { dateReturned: date.value, tools } : { datePickedUp: date.value, tools }
}

async function submit() {
  errors.value = validate()
  if (errors.value.length) return

  saving.value = true
  try {
    await (isReturn ? processReturn(rentalId, requestBody()) : recordCheckout(rentalId, requestBody()))
    router.push({ name: 'employee-rental-details', params: { id: rentalId }, query: { done: props.mode } })
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <main class="page">
    <RouterLink class="back-link" :to="{ name: 'employee-rental-details', params: { id: rentalId } }">
      ← Back to rental #{{ rentalId }}
    </RouterLink>

    <header class="page-header">
      <div>
        <h1>{{ config.title }} · Rental #{{ rentalId }}</h1>
        <p>{{ config.intro }}</p>
      </div>
    </header>

    <ErrorMessage :messages="loadErrors" />
    <p v-if="loading" class="muted" role="status">Loading rental…</p>

    <section v-if="rental && !canSubmit" class="card">
      <p class="message message-warning" role="status">{{ config.wrongStatus }}</p>
      <RouterLink class="button button-secondary" :to="{ name: 'employee-rental-details', params: { id: rentalId } }">
        View rental
      </RouterLink>
    </section>

    <form v-else-if="rental" class="card" novalidate @submit.prevent="submit">
      <p class="muted">
        Customer: {{ rental.customerUsername ?? 'not recorded' }} · Rental period
        {{ formatDate(rental.startDate) }} to {{ formatDate(rental.endDate) }}
        <template v-if="isReturn"> · Picked up {{ formatDate(rental.datePickedUp) }}</template>
      </p>

      <div class="form-field">
        <label for="rental-date">{{ config.dateLabel }}</label>
        <input id="rental-date" v-model="date" type="date" :min="minDate" :max="maxDate" required />
      </div>

      <h2 class="tools-heading">Tools ({{ rental.tools.length }})</h2>
      <p v-if="isReturn" class="form-hint">Every tool in the rental must be returned together.</p>
      <ToolConditionFields
        v-for="(tool, index) in rental.tools"
        :key="tool.id"
        v-model:entry="entries[index]"
        :tool="tool"
        :show-repair="isReturn"
      />

      <ErrorMessage :messages="errors" />

      <div class="form-actions">
        <button type="submit" class="button" :disabled="saving">
          {{ saving ? config.savingLabel : config.submitLabel }}
        </button>
        <RouterLink class="button button-secondary" :to="{ name: 'employee-rental-details', params: { id: rentalId } }">
          Cancel
        </RouterLink>
      </div>
    </form>
  </main>
</template>

<style scoped>
.tools-heading {
  margin: 1.5rem 0 0.5rem;
  font-size: 1.2rem;
}

.message-warning {
  margin-top: 0;
  background: var(--color-warning-background);
  color: var(--color-warning);
}
</style>

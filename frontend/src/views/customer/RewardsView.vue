<script setup>
import { computed, onMounted, ref } from 'vue'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import { getToolTypes } from '../../api/inventory'
import { formatAmount, getMyIncentives } from '../../services/discounts'
import { dayBefore, formatDate } from '../../utils/dates'

const incentives = ref([])
const toolTypeNames = ref({})
const loading = ref(true)
const errors = ref([])

// Rewards the customer already has first, then the ones they are closest to.
const sortedIncentives = computed(() =>
  [...incentives.value].sort(
    (a, b) => Number(b.qualified) - Number(a.qualified) || a.remaining - b.remaining || a.discountId - b.discountId,
  ),
)

const qualifiedCount = computed(() => incentives.value.filter((incentive) => incentive.qualified).length)

function plural(count, word) {
  return `${count} ${word}${count === 1 ? '' : 's'}`
}

// e.g. "15% off workshop registrations" or "$10.00 off rentals of Drill, Saw"
function title(incentive) {
  const amount = formatAmount(incentive)
  if (incentive.appliesToWorkshop) return `${amount} off workshop registrations`
  if (!incentive.eligibleToolTypeIds.length) return `${amount} off tool rentals`
  const names = incentive.eligibleToolTypeIds.map((id) => toolTypeNames.value[id] ?? `tool type ${id}`)
  return `${amount} off rentals of ${names.join(', ')}`
}

// What the customer has to do, e.g. "Rent 5 tools within 30 days".
function goal(incentive) {
  const threshold = Math.ceil(incentive.threshold)
  return incentive.ruleType === 'WORKSHOPS_ATTENDED_IN_LAST_YEAR'
    ? `Attend ${plural(threshold, 'workshop')} within a year`
    : `Rent ${plural(threshold, 'tool')} within 30 days`
}

function progressText(incentive) {
  const threshold = Math.ceil(incentive.threshold)
  const current = Math.min(incentive.current, threshold)
  if (incentive.qualified) return `${current} of ${threshold} · you qualify`
  return `${current} of ${threshold} · ${Math.ceil(incentive.remaining)} more to go`
}

async function load() {
  try {
    const [loadedIncentives, toolTypes] = await Promise.all([getMyIncentives(), getToolTypes()])
    incentives.value = loadedIncentives
    toolTypeNames.value = Object.fromEntries(toolTypes.map((type) => [type.id, type.name]))
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Your rewards</h1>
        <p>
          Discounts you earn by renting tools and attending workshops. Once you qualify, the discount is applied
          automatically when you pay.
        </p>
      </div>
    </header>

    <ErrorMessage :messages="errors" />
    <p v-if="loading" class="muted" role="status">Loading your rewards…</p>

    <template v-else-if="!errors.length">
      <p v-if="!incentives.length" class="empty-state">There are no rewards running right now. Check back later.</p>

      <template v-else>
        <p class="summary" role="status">
          You qualify for {{ qualifiedCount }} of {{ plural(incentives.length, 'reward') }}.
        </p>

        <ul class="rewards">
          <li v-for="incentive in sortedIncentives" :key="incentive.discountId" class="card reward">
            <article :aria-labelledby="`reward-${incentive.discountId}`">
              <header class="reward-header">
                <h2 :id="`reward-${incentive.discountId}`">{{ title(incentive) }}</h2>
                <!-- The text says the status, so the colour is never the only cue. -->
                <span v-if="incentive.qualified" class="status-badge status-qualified">Qualified</span>
                <span v-else class="status-badge status-in-progress">In progress</span>
              </header>

              <p>{{ goal(incentive) }}</p>

              <label :for="`progress-${incentive.discountId}`" class="visually-hidden">
                Progress toward {{ title(incentive) }}
              </label>
              <progress
                :id="`progress-${incentive.discountId}`"
                :max="Math.ceil(incentive.threshold)"
                :value="Math.min(incentive.current, Math.ceil(incentive.threshold))"
              ></progress>
              <p class="progress-text">{{ progressText(incentive) }}</p>

              <p class="muted">Available until {{ formatDate(dayBefore(incentive.endDate)) }}</p>
            </article>
          </li>
        </ul>
      </template>
    </template>
  </main>
</template>

<style scoped>
.summary {
  margin-bottom: 1rem;
  font-weight: 600;
}

.rewards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(18rem, 1fr));
  gap: 1rem;
  margin: 0;
  padding: 0;
  list-style: none;
}

/* Cards in a grid sit side by side, so the default spacing between stacked cards is removed. */
.rewards .card + .card {
  margin-top: 0;
}

.reward-header {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.5rem;
  margin-bottom: 0.5rem;
}

.reward-header h2 {
  font-size: 1.1rem;
}

progress {
  width: 100%;
  height: 0.9rem;
  margin-top: 0.75rem;
  accent-color: var(--color-primary);
}

.progress-text {
  margin-bottom: 0.5rem;
  font-weight: 600;
}

.status-qualified {
  background: var(--color-success-background);
  color: var(--color-success);
}

.status-in-progress {
  background: var(--color-background);
  color: var(--color-text-muted);
}
</style>

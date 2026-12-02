<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { getToolTypes } from '../api/inventory'
import { formatDate } from '../utils/dates'
import { cancelWorkshop, deleteWorkshop, getEmployees, getWorkshops } from '../api/workshops'

const route = useRoute()
const router = useRouter()

const workshops = ref([])
const employees = ref([])
const toolTypes = ref([])
const loading = ref(true) // true until the first load finishes
const busy = ref(false) // true while a cancel/delete is in progress, to disable buttons
const error = ref('')
// The form page comes back here with ?saved=scheduled or ?saved=updated.
const SAVED_MESSAGES = { scheduled: 'Workshop scheduled.', updated: 'Workshop updated.' }
const success = ref(SAVED_MESSAGES[route.query.saved] ?? '')
const messageArea = ref(null) // wraps the messages, to scroll them into view

// Looks up display names, since workshops only store the instructor and tool type ids.
function instructorName(id) {
  return employees.value.find((e) => e.id === id)?.username ?? `#${id}`
}

function toolTypeName(id) {
  return toolTypes.value.find((t) => t.id === id)?.name ?? '—'
}

// e.g. "Dec 15, 2026", or "Dec 15, 2026 to Dec 16, 2026" for a multi-day workshop.
function dateRange(workshop) {
  const start = formatDate(workshop.startDate)
  return workshop.endDate === workshop.startDate
    ? start
    : `${start} to ${formatDate(workshop.endDate)}`
}

// The backend sends times as HH:mm:ss; the table only needs HH:mm.
function shortTime(time) {
  return time.slice(0, 5)
}

// Fetches all three lists in parallel.
async function loadPage() {
  try {
    // The leading ; stops this line from joining the previous one (no semicolons in this codebase).
    ;[workshops.value, employees.value, toolTypes.value] = await Promise.all([
      getWorkshops(),
      getEmployees(),
      getToolTypes(),
    ])
    // This updates the properties of teh special vue variables so they get updated and trigger a ui
    // update.
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

// Runs a cancel/delete, shows the result, and reloads the page data.
// Expects a function as input.
async function run(action, message) {
  router.replace({ query: {} }) // drop ?saved so a reload doesn't show it again
  error.value = ''
  success.value = ''
  busy.value = true
  try {
    await action()
    success.value = message
    await loadPage()
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
    showMessage()
  }
}

// The messages are above the table, so on a small screen they can be scrolled out of view.
async function showMessage() {
  await nextTick()
  messageArea.value?.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
}

async function cancel(workshop) {
  if (
    !confirm(
      `Cancel the workshop on ${formatDate(workshop.startDate)}? Customers will no longer see it.`,
    )
  )
    return
  await run(() => cancelWorkshop(workshop.id), 'Workshop cancelled.')
}

async function remove(workshop) {
  if (!confirm(`Delete the workshop on ${formatDate(workshop.startDate)}? This cannot be undone.`))
    return
  await run(() => deleteWorkshop(workshop.id), 'Workshop deleted.')
}

onMounted(loadPage)
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Manage workshops</h1>
        <p>Schedule, edit and cancel training workshops.</p>
      </div>
      <RouterLink class="button" :to="{ name: 'manager-workshop-new' }">
        Schedule workshop
      </RouterLink>
    </header>

    <div ref="messageArea">
      <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
      <p v-if="success" class="message message-success" role="status">{{ success }}</p>
    </div>

    <p v-if="loading" class="muted" role="status">Loading workshops…</p>

    <template v-else>
      <section class="card" aria-labelledby="upcoming-heading">
        <h2 id="upcoming-heading">Upcoming workshops</h2>

        <p v-if="workshops.length === 0" class="empty-state">No upcoming workshops.</p>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th scope="col">Dates</th>
                <th scope="col">Time</th>
                <th scope="col">Instructor</th>
                <th scope="col">Tool</th>
                <th scope="col">Price</th>
                <th scope="col">Seats left</th>
                <!-- Header text only read by screen readers. -->
                <th scope="col"><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="w in workshops" :key="w.id">
                <td>
                  {{ dateRange(w) }}
                </td>
                <td>{{ shortTime(w.startTime) }}–{{ shortTime(w.endTime) }}</td>
                <td>{{ instructorName(w.teacherId) }}</td>
                <td>{{ toolTypeName(w.toolTypeId) }}</td>
                <td>${{ w.price.toFixed(2) }}</td>
                <td>{{ w.availableSeats }} / {{ w.capacity }}</td>
                <td>
                  <div class="actions">
                    <RouterLink
                      class="button button-secondary button-small"
                      :to="{ name: 'manager-workshop-edit', params: { id: w.id } }"
                    >
                      Edit
                    </RouterLink>
                    <button
                      type="button"
                      class="button button-secondary button-small"
                      :disabled="busy"
                      @click="cancel(w)"
                    >
                      Cancel
                    </button>
                    <button
                      type="button"
                      class="button button-danger button-small"
                      :disabled="busy"
                      @click="remove(w)"
                    >
                      Delete
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </main>
</template>

<style scoped>
section h2 {
  margin-bottom: 1rem;
  font-size: 1.2rem;
}
</style>

<script setup>
import { onMounted, ref } from 'vue'
import { getToolTypes } from '../api/inventory'
import {
  cancelWorkshop,
  createWorkshop,
  deleteWorkshop,
  getEmployees,
  getWorkshops,
  updateWorkshop,
} from '../api/workshops'

const workshops = ref([])
const employees = ref([])
const toolTypes = ref([])
const loading = ref(true) // true until the first load finishes
const busy = ref(false) // true while a create/update/cancel/delete is in progress, to disable buttons
const error = ref('')
const success = ref('')

// The id being edited, or null when the form adds a new workshop.
const editingId = ref(null)
const form = ref(emptyForm())

function emptyForm() {
  return {
    startDate: '',
    endDate: '',
    startTime: '',
    endTime: '',
    capacity: 10,
    price: 0,
    teacherId: '',
    toolTypeId: '',
  }
}

// Looks up display names, since workshops only store the instructor and tool type ids.
function instructorName(id) {
  return employees.value.find((e) => e.id === id)?.username ?? `#${id}`
}

function toolTypeName(id) {
  return toolTypes.value.find((t) => t.id === id)?.name ?? '—'
}

// The backend sends times as HH:mm:ss; time inputs and the table only need HH:mm.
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

// Runs a create/update/cancel/delete, shows the result, and reloads the page data.
// Expects a function as input.
async function run(action, message) {
  error.value = ''
  success.value = ''
  busy.value = true
  try {
    await action()
    success.value = message
    await loadPage()
    return true
  } catch (e) {
    error.value = e.message
    return false
  } finally {
    busy.value = false
  }
}

// Fills the form with a workshop's values and switches it to edit mode.
function edit(workshop) {
  editingId.value = workshop.id
  form.value = {
    startDate: workshop.startDate,
    endDate: workshop.endDate,
    startTime: shortTime(workshop.startTime),
    endTime: shortTime(workshop.endTime),
    capacity: workshop.capacity,
    price: workshop.price,
    teacherId: workshop.teacherId,
    toolTypeId: workshop.toolTypeId,
  }
}

function resetForm() {
  editingId.value = null
  form.value = emptyForm()
}

// Creates or updates depending on whether a workshop is being edited.
async function save() {
  const id = editingId.value
  const ok = await run(
    // ternary POST or PUT
    () => (id ? updateWorkshop(id, form.value) : createWorkshop(form.value)),
    id ? 'Workshop updated.' : 'Workshop scheduled.',
  )
  if (ok) resetForm()
}

// Cancelled workshops are no longer listed, so cancelling also clears the form if it was editing it.
async function cancel(workshop) {
  if (!confirm(`Cancel the workshop on ${workshop.startDate}? Customers will no longer see it.`))
    return
  const ok = await run(() => cancelWorkshop(workshop.id), 'Workshop cancelled.')
  if (ok && editingId.value === workshop.id) resetForm()
}

async function remove(workshop) {
  if (!confirm(`Delete the workshop on ${workshop.startDate}? This cannot be undone.`)) return
  const ok = await run(() => deleteWorkshop(workshop.id), 'Workshop deleted.')
  if (ok && editingId.value === workshop.id) resetForm()
}

onMounted(loadPage)
</script>

<template>
  <main>
    <h1>Workshops</h1>

    <p v-if="error" class="message error" role="alert">{{ error }}</p>
    <p v-if="success" class="message success" role="status">{{ success }}</p>

    <p v-if="loading">Loading workshops…</p>

    <template v-else>
      <p v-if="employees.length === 0 || toolTypes.length === 0">
        Scheduling a workshop needs at least one employee account and one tool type.
      </p>

      <!-- Same form for scheduling and editing; editingId decides which. -->
      <form v-else @submit.prevent="save">
        <h2>{{ editingId ? 'Edit workshop' : 'Schedule a workshop' }}</h2>
        <label>
          Instructor
          <!-- .number sends ids as numbers, as the backend expects. -->
          <select v-model.number="form.teacherId" required>
            <option value="" disabled>Select an employee</option>
            <option v-for="e in employees" :key="e.id" :value="e.id">{{ e.username }}</option>
          </select>
        </label>
        <label>
          Tool taught
          <select v-model.number="form.toolTypeId" required>
            <option value="" disabled>Select a tool type</option>
            <option v-for="t in toolTypes" :key="t.id" :value="t.id">{{ t.name }}</option>
          </select>
        </label>
        <label>
          Start date
          <input v-model="form.startDate" type="date" required />
        </label>
        <label>
          End date
          <input v-model="form.endDate" type="date" :min="form.startDate" required />
        </label>
        <label>
          Start time
          <input v-model="form.startTime" type="time" required />
        </label>
        <label>
          End time
          <input v-model="form.endTime" type="time" required />
        </label>
        <label>
          Capacity
          <input v-model.number="form.capacity" type="number" min="1" required />
        </label>
        <label>
          Price ($)
          <input v-model.number="form.price" type="number" min="0" step="0.01" required />
        </label>
        <div class="actions">
          <button type="submit" :disabled="busy">{{ editingId ? 'Save' : 'Schedule' }}</button>
          <button v-if="editingId" type="button" @click="resetForm">Cancel editing</button>
        </div>
      </form>

      <section aria-labelledby="upcoming-heading">
        <h2 id="upcoming-heading">Upcoming workshops</h2>

        <p v-if="workshops.length === 0">No upcoming workshops.</p>
        <div v-else class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Dates</th>
                <th>Time</th>
                <th>Instructor</th>
                <th>Tool</th>
                <th>Price</th>
                <th>Seats left</th>
                <!-- Header text only read by screen readers. -->
                <th><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="w in workshops" :key="w.id">
                <td>
                  {{ w.startDate
                  }}<template v-if="w.endDate !== w.startDate"> to {{ w.endDate }}</template>
                </td>
                <td>{{ shortTime(w.startTime) }}–{{ shortTime(w.endTime) }}</td>
                <td>{{ instructorName(w.teacherId) }}</td>
                <td>{{ toolTypeName(w.toolTypeId) }}</td>
                <td>${{ w.price.toFixed(2) }}</td>
                <td>{{ w.availableSeats }} / {{ w.capacity }}</td>
                <td>
                  <div class="actions">
                    <button type="button" :disabled="busy" @click="edit(w)">Edit</button>
                    <button type="button" :disabled="busy" @click="cancel(w)">Cancel</button>
                    <button type="button" class="danger" :disabled="busy" @click="remove(w)">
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
main {
  max-width: 60rem;
  margin: 0 auto;
  padding: 1.5rem 1rem;
}

section {
  margin-top: 2rem;
}

form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.75rem 1rem;
  margin-top: 1rem;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

form h2 {
  width: 100%;
  margin: 0;
  font-size: 1.1rem;
}

label {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  font-weight: 600;
}

input,
select {
  padding: 0.5rem;
  border: 1px solid #9ca3af;
  border-radius: 6px;
  font: inherit;
}

button {
  padding: 0.5rem 0.9rem;
  border: 0;
  border-radius: 6px;
  background: #174a6e;
  color: white;
  font: inherit;
  cursor: pointer;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

button.danger {
  background: #b42318;
}

.actions {
  display: flex;
  gap: 0.5rem;
}

/* Lets wide tables scroll sideways on narrow screens. */
.table-wrap {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 0.5rem;
  border-bottom: 1px solid var(--color-border);
  text-align: left;
}

.message {
  padding: 0.75rem;
  border-radius: 6px;
}

.error {
  background: #fde8e8;
  color: #8a1c1c;
}

.success {
  background: #e3f4e8;
  color: #1d5b33;
}

/* Hidden on screen but still read by screen readers. */
.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
}
</style>

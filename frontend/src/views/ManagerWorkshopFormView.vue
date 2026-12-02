<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { getToolTypes } from '../api/inventory'
import { createWorkshop, getEmployees, getWorkshop, updateWorkshop } from '../api/workshops'

// The same page schedules (/manager/workshops/new) and edits (/manager/workshops/:id/edit) a workshop.
const route = useRoute()
const router = useRouter()
const workshopId = route.params.id

const employees = ref([])
const toolTypes = ref([])
const loading = ref(true) // true until the first load finishes
const saving = ref(false)
const loadError = ref('') // e.g. the workshop to edit was not found; hides the form
const error = ref('')
const form = ref({
  startDate: '',
  endDate: '',
  startTime: '',
  endTime: '',
  capacity: 10,
  price: 0,
  teacherId: '',
  toolTypeId: '',
})

// The backend sends times as HH:mm:ss; time inputs only need HH:mm.
function shortTime(time) {
  return time.slice(0, 5)
}

// Fetches the dropdown options, and the workshop when editing.
async function load() {
  try {
    ;[employees.value, toolTypes.value] = await Promise.all([getEmployees(), getToolTypes()])
    if (workshopId) {
      const w = await getWorkshop(workshopId)
      form.value = {
        startDate: w.startDate,
        endDate: w.endDate,
        startTime: shortTime(w.startTime),
        endTime: shortTime(w.endTime),
        capacity: w.capacity,
        price: w.price,
        teacherId: w.teacherId,
        toolTypeId: w.toolTypeId,
      }
    }
  } catch (e) {
    loadError.value = e.message
  } finally {
    loading.value = false
  }
}

// Saves, then goes back to the list, which shows what happened.
async function save() {
  error.value = ''
  saving.value = true
  try {
    if (workshopId) await updateWorkshop(workshopId, form.value)
    else await createWorkshop(form.value)
    router.push({
      name: 'manager-workshops',
      query: { saved: workshopId ? 'updated' : 'scheduled' },
    })
  } catch (e) {
    error.value = e.message
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <RouterLink class="back-link" :to="{ name: 'manager-workshops' }"
      >← Back to workshops</RouterLink
    >

    <header class="page-header">
      <div>
        <h1>{{ workshopId ? 'Edit workshop' : 'Schedule a workshop' }}</h1>
        <p>
          {{
            workshopId
              ? 'Registered customers keep their seats.'
              : 'Customers can register once it is scheduled.'
          }}
        </p>
      </div>
    </header>

    <p v-if="loading" class="muted" role="status">Loading…</p>

    <p v-else-if="loadError" class="message message-error" role="alert">{{ loadError }}</p>

    <p
      v-else-if="!workshopId && (employees.length === 0 || toolTypes.length === 0)"
      class="empty-state"
    >
      Scheduling a workshop needs at least one employee account and one tool type.
    </p>

    <form v-else class="card" @submit.prevent="save">
      <div class="row">
        <div class="form-field">
          <label for="workshop-instructor">Instructor</label>
          <!-- .number sends ids as numbers, as the backend expects. -->
          <select id="workshop-instructor" v-model.number="form.teacherId" required>
            <option value="" disabled>Select an employee</option>
            <option v-for="e in employees" :key="e.id" :value="e.id">{{ e.username }}</option>
          </select>
        </div>
        <div class="form-field">
          <label for="workshop-tool">Tool taught</label>
          <select id="workshop-tool" v-model.number="form.toolTypeId" required>
            <option value="" disabled>Select a tool type</option>
            <option v-for="t in toolTypes" :key="t.id" :value="t.id">{{ t.name }}</option>
          </select>
        </div>
      </div>

      <div class="row">
        <div class="form-field">
          <label for="workshop-start-date">Start date</label>
          <input id="workshop-start-date" v-model="form.startDate" type="date" required />
        </div>
        <div class="form-field">
          <label for="workshop-end-date">End date</label>
          <input
            id="workshop-end-date"
            v-model="form.endDate"
            type="date"
            :min="form.startDate"
            required
          />
        </div>
      </div>

      <div class="row">
        <div class="form-field">
          <label for="workshop-start-time">Start time</label>
          <input id="workshop-start-time" v-model="form.startTime" type="time" required />
        </div>
        <div class="form-field">
          <label for="workshop-end-time">End time</label>
          <input id="workshop-end-time" v-model="form.endTime" type="time" required />
          <p class="form-hint">The same hours apply to every day of the workshop.</p>
        </div>
      </div>

      <div class="row">
        <div class="form-field">
          <label for="workshop-capacity">Capacity</label>
          <input
            id="workshop-capacity"
            v-model.number="form.capacity"
            type="number"
            min="1"
            required
          />
        </div>
        <div class="form-field">
          <label for="workshop-price">Price ($)</label>
          <input
            id="workshop-price"
            v-model.number="form.price"
            type="number"
            min="0"
            step="0.01"
            required
          />
        </div>
      </div>

      <p v-if="error" class="message message-error" role="alert">{{ error }}</p>

      <div class="form-actions">
        <button type="submit" class="button" :disabled="saving">
          {{ saving ? 'Saving…' : workshopId ? 'Save changes' : 'Schedule workshop' }}
        </button>
        <RouterLink class="button button-secondary" :to="{ name: 'manager-workshops' }">
          Cancel
        </RouterLink>
      </div>
    </form>
  </main>
</template>

<style scoped>
/* Pairs of related fields side by side, stacking on narrow screens. */
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 0 1.5rem;
}

.row .form-field {
  flex: 1 1 14rem;
}
</style>

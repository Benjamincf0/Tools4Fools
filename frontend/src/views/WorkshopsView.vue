<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { apiFetch, apiSend, readJson } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const workshops = ref([])
const toolTypes = ref([])
const selected = ref(null)
const loading = ref(true)
const busy = ref(false)
const error = ref('')
const receipt = ref(null)

async function loadWorkshops() {
  loading.value = true
  error.value = ''
  try {
    workshops.value = await readJson(await apiFetch('/workshops'))
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function showDetails(id) {
  error.value = ''
  receipt.value = null
  busy.value = true
  try {
    selected.value = await readJson(await apiFetch(`/workshops/${id}`))
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}

async function register() {
  error.value = ''
  busy.value = true
  try {
    const response = await apiSend(`/workshops/${selected.value.id}/registrations`, 'POST', {
      paymentToken: 'sim-approved',
    })
    if (response.status === 401) {
      auth.account = null
      throw new Error('Your session has expired. Please log in again.')
    }
    receipt.value = await readJson(response)
    // Registration is already complete even if refreshing the list fails.
    try {
      workshops.value = await readJson(await apiFetch('/workshops'))
      selected.value = await readJson(await apiFetch(`/workshops/${selected.value.id}`))
    } catch {
      error.value = 'Registration succeeded, but the workshop details could not be refreshed.'
    }
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}

function toolType(id) {
  if (id == null) return 'Not specified'
  return toolTypes.value.find((type) => type.id === id)?.name ?? `Tool type #${id}`
}

function date(value) {
  return value?.slice(0, 10) ?? '—'
}

function price(value) {
  return Number(value).toFixed(2)
}

onMounted(async () => {
  await Promise.all([
    loadWorkshops(),
    auth.restoreSession(),
    apiFetch('/tool-types').then(readJson).then((types) => { toolTypes.value = types }).catch(() => {}),
  ])
  const id = Number(route.query.selected)
  if (Number.isInteger(id) && id > 0) await showDetails(id)
})
</script>

<template>
  <main class="page">
    <div class="page-header">
      <div><h1>Workshops</h1><p>Browse upcoming workshops and register for a place.</p></div>
    </div>
    <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
    <p v-if="receipt" class="message message-success" role="status">
      Registration complete. Confirmation #{{ receipt.id }}. Charged ${{ price(receipt.amount) }}<span v-if="receipt.originalPrice !== receipt.amount"> (original price ${{ price(receipt.originalPrice) }})</span>.
    </p>
    <p v-if="loading">Loading workshops…</p>
    <template v-else>
      <section class="card" aria-labelledby="upcoming-heading">
        <h2 id="upcoming-heading">Upcoming workshops</h2>
        <p v-if="!workshops.length">There are no upcoming workshops.</p>
        <div v-else class="table-wrapper"><table class="data-table">
          <thead><tr><th>Workshop</th><th>Dates</th><th>Time</th><th>Price</th><th>Seats</th><th><span class="visually-hidden">Details</span></th></tr></thead>
          <tbody><tr v-for="workshop in workshops" :key="workshop.id">
            <td>{{ toolType(workshop.toolTypeId) }} (#{{ workshop.id }})</td><td>{{ date(workshop.startDate) }} to {{ date(workshop.endDate) }}</td>
            <td>{{ workshop.startTime }}–{{ workshop.endTime }}</td><td>${{ price(workshop.price) }}</td>
            <td>{{ workshop.availableSeats }} / {{ workshop.capacity }}</td>
            <td><button class="button button-small" type="button" :disabled="busy" @click="showDetails(workshop.id)">Details</button></td>
          </tr></tbody>
        </table></div>
      </section>
      <section v-if="selected" class="card" aria-labelledby="details-heading">
        <h2 id="details-heading">Workshop #{{ selected.id }}</h2>
        <p>{{ date(selected.startDate) }} to {{ date(selected.endDate) }}, {{ selected.startTime }}–{{ selected.endTime }}</p>
        <p>Instructor ID: {{ selected.teacherId }} · Tool type: {{ toolType(selected.toolTypeId) }}</p>
        <p>${{ price(selected.price) }} · {{ selected.availableSeats }} seats available</p>
        <p>Registration closes 24 hours before the workshop starts.</p>
        <p>Payment is simulated; no real money is charged. Any eligible discount is calculated by the server.</p>
        <p v-if="!auth.account"><RouterLink :to="{ name: 'login', query: { redirect: `/workshops?selected=${selected.id}` } }">Log in</RouterLink> before registering.</p>
        <button v-else class="button" type="button" :disabled="busy || selected.availableSeats === 0 || !!receipt" @click="register">
          {{ busy ? 'Registering…' : 'Register with simulated payment' }}
        </button>
      </section>
    </template>
  </main>
</template>

<style scoped>
.card h2 { margin-bottom: 1rem; }
.card p { margin: .65rem 0; }
.card + .card { margin-top: 1.5rem; }
</style>

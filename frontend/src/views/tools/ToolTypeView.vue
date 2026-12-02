<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BreadcrumbNav from '../../components/common/BreadcrumbNav.vue'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import RentalDatePicker from '../../components/tools/RentalDatePicker.vue'
import {
  TOOL_CATEGORIES,
  categorySlug,
  getToolType,
  isToolTypeAvailable,
  toolTypeImageUrl,
} from '../../services/tools'
import { useRentalDatesStore } from '../../stores/rentalDates'

const route = useRoute()
const router = useRouter()
const dates = useRentalDatesStore()

const toolType = ref(null)
const loading = ref(true)
const errors = ref([])

const quantity = ref(1)
const datePicker = ref(null)
// true or false once checked for the current dates and quantity, null before that.
const available = ref(null)
const availabilityErrors = ref([])
const cartMessage = ref('')

// Tools > Category > #id. Until the tool type loads, only the Tools link is known.
const breadcrumbs = computed(() => {
  const items = [{ label: 'Tools', to: { name: 'tools' } }]
  if (toolType.value) {
    const category = toolType.value.category
    items.push({
      label: TOOL_CATEGORIES[category] ?? category,
      to: { name: 'tool-category', params: { category: categorySlug(category) } },
    })
  }
  items.push({ label: `#${route.params.id}` })
  return items
})

async function loadToolType() {
  try {
    toolType.value = await getToolType(route.params.id)
    // If the tool type moved to another category, or the link had the wrong one, show the right URL.
    const slug = categorySlug(toolType.value.category)
    if (route.params.category !== slug) {
      router.replace({ name: 'tool-type', params: { category: slug, id: toolType.value.id } })
    }
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

// Runs when the tool type loads and whenever the dates or the quantity change.
let latestCheck = 0
watch([toolType, () => dates.startDate, () => dates.endDate, quantity], async () => {
  const check = ++latestCheck
  available.value = null
  availabilityErrors.value = []
  cartMessage.value = ''
  if (!toolType.value || !dates.hasDates) return

  try {
    const result = await isToolTypeAvailable(
      toolType.value.id,
      dates.startDate,
      dates.endDate,
      quantity.value,
    )
    // Ignore an answer for dates or a quantity that have changed since.
    if (check === latestCheck) available.value = result
  } catch (error) {
    if (check === latestCheck) availabilityErrors.value = error.messages ?? [error.message]
  }
})

// A typed quantity that isn't a whole number of at least 1 goes back to the last valid one.
function typeQuantity(event) {
  const typed = Number(event.target.value)
  if (Number.isInteger(typed) && typed >= 1) quantity.value = typed
  event.target.value = quantity.value
}

// TODO: add the tool type, dates and quantity to the cart once there is one.
function addToCart() {
  cartMessage.value = 'The cart is not available yet, so nothing was added.'
}

onMounted(loadToolType)
</script>

<template>
  <main class="page">
    <BreadcrumbNav :items="breadcrumbs" />

    <ErrorMessage :messages="errors" />
    <p v-if="loading" class="muted" role="status">Loading tool…</p>

    <template v-if="toolType">
      <header class="page-header">
        <div>
          <h1>{{ toolType.name }}</h1>
        </div>
      </header>

      <div class="tool-layout">
        <section class="card">
          <img class="tool-image" :src="toolTypeImageUrl(toolType)" :alt="toolType.name" />
        </section>

        <section class="rental-options" aria-label="Rental options">
          <p><strong>Daily Rate:</strong> ${{ toolType.dailyRate.toFixed(2) }}</p>

          <div class="option">
            <p><strong>Dates Selected:</strong> {{ dates.label || 'None' }}</p>
            <RentalDatePicker ref="datePicker" text />
          </div>

          <div class="option">
            <label for="quantity"><strong>Quantity:</strong></label>
            <div class="quantity">
              <button
                type="button"
                class="button button-secondary button-small"
                aria-label="Decrease quantity"
                :disabled="quantity <= 1"
                @click="quantity--"
              >
                −
              </button>
              <input
                id="quantity"
                type="text"
                inputmode="numeric"
                autocomplete="off"
                :value="quantity"
                @change="typeQuantity"
              />
              <button
                type="button"
                class="button button-secondary button-small"
                aria-label="Increase quantity"
                @click="quantity++"
              >
                +
              </button>
            </div>
          </div>

          <ErrorMessage :messages="availabilityErrors" />

          <button v-if="!dates.hasDates" type="button" class="button" @click="datePicker.open()">
            Choose Dates to Rent
          </button>
          <!-- Disabled until the check says the tools are available. -->
          <button v-else type="button" class="button" :disabled="!available" @click="addToCart">
            {{ available === false ? 'Unavailable' : 'Add to Cart' }}
          </button>
          <p v-if="cartMessage" class="muted" role="status">{{ cartMessage }}</p>
        </section>
      </div>

      <section class="description">
        <h2>{{ toolType.name }}</h2>
        <p v-if="toolType.description" class="description-text">{{ toolType.description }}</p>
        <p v-else class="muted">No description yet.</p>
      </section>
    </template>
  </main>
</template>

<style scoped>
.tool-layout {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(20rem, 100%), 1fr));
  gap: 2rem;
}

.tool-image {
  display: block;
  width: 100%;
  height: 22rem;
  object-fit: contain;
}

.rental-options {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1.25rem;
  font-size: 1.05rem;
}

.option {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem 1.25rem;
}

.quantity {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.quantity input {
  width: 3.5rem;
  padding: 0.35rem;
  border: 1px solid var(--color-input-border);
  border-radius: 4px;
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
  text-align: center;
}

.description {
  margin-top: 2rem;
}

.description h2 {
  margin-bottom: 0.75rem;
  font-size: 1.25rem;
}

/* Shows the newlines the manager typed. */
.description-text {
  max-width: 65ch;
  white-space: pre-line;
  overflow-wrap: anywhere;
}
</style>

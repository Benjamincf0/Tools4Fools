<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BreadcrumbNav from '../../components/common/BreadcrumbNav.vue'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import RentalDatePicker from '../../components/tools/RentalDatePicker.vue'
import ToolTypeReviews from '../../components/reviews/ToolTypeReviews.vue'
import {
  TOOL_CATEGORIES,
  categorySlug,
  getToolType,
  isToolTypeAvailable,
  toolTypeImageUrl,
} from '../../services/tools'
import { getQuote, hasRequiredCertificate } from '../../services/rentals'
import { useAuthStore } from '../../stores/auth'
import { useCartStore } from '../../stores/cart'
import { useRentalDatesStore } from '../../stores/rentalDates'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()
const dates = useRentalDatesStore()

const toolType = ref(null)
const loading = ref(true)
const errors = ref([])

const quantity = ref(1)
// true or false once checked for the current dates and quantity, null before that.
const available = ref(null)
const availabilityErrors = ref([])
// Whether the user has the certificate this tool type needs (true if it needs none), null until it is known.
const certified = ref(null)
const certificateErrors = ref([])
// The price for the current dates and quantity, null until it is known.
const quote = ref(null)
const quoteErrors = ref([])
const adding = ref(false)
const cartMessage = ref('')
const cartErrors = ref([])

// The same problem, e.g. a start date that is now in the past, can come back from several requests.
const rentalErrors = computed(() => [
  ...new Set([
    ...certificateErrors.value,
    ...availabilityErrors.value,
    ...quoteErrors.value,
    ...cartErrors.value,
  ]),
])

// Tools of this type already in the cart for overlapping dates; they can't be rented twice.
const quantityInCart = computed(() =>
  toolType.value && dates.hasDates
    ? cart.quantityDuring(toolType.value.id, dates.startDate, dates.endDate)
    : 0,
)

// Why the tool can't be added to the cart, or '' if nothing is known to prevent it.
const cartBlockedMessage = computed(() => {
  if (!auth.account) {
    return dates.hasDates
      ? 'Please log in to add to cart'
      : 'Please log in and select dates to add to cart'
  }
  if (!cart.canUse) return 'Only customers or employees may add tools to cart'
  if (certified.value === false) {
    return 'You must complete a certification workshop for this tool before you can rent it'
  }
  if (!dates.hasDates) return 'Please select dates to add to cart'
  if (available.value === false) {
    return quantityInCart.value
      ? `Unavailable during selected dates (${quantityInCart.value} already in your cart)`
      : 'Unavailable during selected dates'
  }
  return ''
})

const canAddToCart = computed(
  () =>
    !cartBlockedMessage.value &&
    certified.value === true &&
    available.value === true &&
    !adding.value,
)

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

// Runs when the tool type loads and when the user logs in or out.
let latestCertificateCheck = 0
watch([toolType, () => cart.canUse, () => auth.account?.id], async () => {
  const check = ++latestCertificateCheck
  certified.value = null
  certificateErrors.value = []
  if (!toolType.value || !cart.canUse) return
  if (!toolType.value.requiresCertification) {
    certified.value = true
    return
  }

  try {
    const result = await hasRequiredCertificate(toolType.value.id)
    if (check === latestCertificateCheck) certified.value = result
  } catch (error) {
    if (check === latestCertificateCheck) {
      certificateErrors.value = error.messages ?? [error.message]
    }
  }
})

const rentalInputs = [toolType, () => dates.startDate, () => dates.endDate, quantity]

// Runs when the tool type loads and whenever the dates, the quantity or the cart change.
let latestCheck = 0
watch([...rentalInputs, quantityInCart], async () => {
  const check = ++latestCheck
  available.value = null
  availabilityErrors.value = []
  if (!toolType.value || !dates.hasDates) return

  try {
    const result = await isToolTypeAvailable(
      toolType.value.id,
      dates.startDate,
      dates.endDate,
      quantity.value + quantityInCart.value,
    )
    // Ignore an answer for dates or a quantity that have changed since.
    if (check === latestCheck) available.value = result
  } catch (error) {
    if (check === latestCheck) availabilityErrors.value = error.messages ?? [error.message]
  }
})

// Only customers and employees can get a quote, so this also runs when the login is restored.
let latestQuote = 0
watch([...rentalInputs, () => cart.canUse], async () => {
  const request = ++latestQuote
  quote.value = null
  quoteErrors.value = []
  cartMessage.value = ''
  cartErrors.value = []
  if (!toolType.value || !dates.hasDates || !cart.canUse) return

  try {
    const result = await getQuote({
      toolTypeId: toolType.value.id,
      quantity: quantity.value,
      startDate: dates.startDate,
      endDate: dates.endDate,
    })
    if (request === latestQuote) quote.value = result
  } catch (error) {
    if (request === latestQuote) quoteErrors.value = error.messages ?? [error.message]
  }
})

// A typed quantity that isn't a whole number of at least 1 goes back to the last valid one.
function typeQuantity(event) {
  const typed = Number(event.target.value)
  if (Number.isInteger(typed) && typed >= 1) quantity.value = typed
  event.target.value = quantity.value
}

// Adding the same tool type and dates again raises the quantity of the entry already in the cart, which
// needs its own quote: a bulk discount can make the new price differ from the two prices added together.
async function addToCart() {
  const { startDate, endDate } = dates
  const toolTypeId = toolType.value.id
  const added = quantity.value
  const total = added + (cart.find(toolTypeId, startDate, endDate)?.quantity ?? 0)

  adding.value = true
  cartMessage.value = ''
  cartErrors.value = []
  try {
    const rental = { toolTypeId, quantity: total, startDate, endDate }
    const { amount } = await getQuote(rental)
    cart.setEntry({ ...rental, price: amount })
    cartMessage.value = `Added ${added} to your cart.`
  } catch (error) {
    cartErrors.value = error.messages ?? [error.message]
  } finally {
    adding.value = false
  }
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
            <RentalDatePicker text />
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

          <div v-if="cart.canUse && dates.hasDates && !quoteErrors.length">
            <p>
              <strong>Total Rental Price:</strong>
              {{ quote ? `$${quote.amount.toFixed(2)}` : 'Calculating…' }}
            </p>
            <p v-if="quote?.discountIds.length"><strong>Discount has been applied</strong></p>
          </div>

          <ErrorMessage :messages="rentalErrors" />

          <div class="add-to-cart">
            <p v-if="cartBlockedMessage" id="cart-blocked">{{ cartBlockedMessage }}</p>
            <!-- Disabled until the check says the tools are available. -->
            <button
              type="button"
              class="button"
              :disabled="!canAddToCart"
              :aria-describedby="cartBlockedMessage ? 'cart-blocked' : undefined"
              @click="addToCart"
            >
              Add to Cart
            </button>
            <p v-if="cartMessage" class="muted" role="status">{{ cartMessage }}</p>
          </div>
        </section>
      </div>

      <section class="description">
        <h2>{{ toolType.name }}</h2>
        <p v-if="toolType.description" class="description-text">{{ toolType.description }}</p>
        <p v-else class="muted">No description yet.</p>
      </section>

      <ToolTypeReviews :tool-type-id="toolType.id" />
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

.add-to-cart {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
  width: 100%;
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

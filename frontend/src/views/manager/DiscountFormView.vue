<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import { getToolTypes } from '../../api/inventory'
import { RULE_TYPES, createDiscount, getDiscount, updateDiscount } from '../../services/discounts'
import { today } from '../../utils/dates'

const route = useRoute()
const router = useRouter()
// The same page creates (/manager/discounts/new) and edits (/manager/discounts/:id/edit) a discount.
const discountId = route.params.id
const isEdit = Boolean(discountId)

const form = ref({
  ruleType: 'TOOLS_RENTED_IN_LAST_MONTH',
  appliesToWorkshop: false,
  amountType: 'percentage',
  amount: 10,
  threshold: 1,
  startDate: today(),
  endDate: '',
  combinable: false,
  eligibleToolTypeIds: [],
})
const toolTypes = ref([])
const loading = ref(true)
const loadErrors = ref([])
const errors = ref([])
const saving = ref(false)

// Bulk rental discounts only apply to rentals and workshop loyalty only to workshops,
// so for those rules "Applies to" is fixed instead of chosen.
const fixedTarget = computed(() => {
  if (form.value.ruleType === 'TOOL_QUANTITY') return 'rentals'
  if (form.value.ruleType === 'WORKSHOPS_ATTENDED_IN_LAST_YEAR') return 'workshops'
  return null
})

watch(fixedTarget, (target) => {
  if (target) form.value.appliesToWorkshop = target === 'workshops'
})

// Tool types are only allowed on rental discounts.
watch(
  () => form.value.appliesToWorkshop,
  (workshops) => {
    if (workshops) form.value.eligibleToolTypeIds = []
  },
)

const thresholdHint = computed(
  () =>
    ({
      TOOL_QUANTITY: 'Number of tools in one rental.',
      TOOLS_RENTED_IN_LAST_MONTH: 'Number of tools the customer rented in the last 30 days.',
      WORKSHOPS_ATTENDED_IN_LAST_YEAR: 'Number of workshops the customer attended in the last year.',
    })[form.value.ruleType],
)

function fromDiscount(discount) {
  const percentage = discount.percentageDiscount > 0
  return {
    ruleType: discount.ruleType,
    appliesToWorkshop: discount.appliesToWorkshop,
    amountType: percentage ? 'percentage' : 'fixed',
    amount: percentage ? discount.percentageDiscount : discount.fixedDiscount,
    threshold: discount.threshold,
    startDate: discount.startDate,
    endDate: discount.endDate,
    combinable: discount.combinable,
    eligibleToolTypeIds: [...discount.eligibleToolTypeIds],
  }
}

// The backend takes both amounts and requires exactly one of them to be set.
function requestBody() {
  const { amountType, amount, ...rest } = form.value
  return {
    ...rest,
    percentageDiscount: amountType === 'percentage' ? amount : 0,
    fixedDiscount: amountType === 'fixed' ? amount : 0,
    eligibleToolTypeIds: rest.appliesToWorkshop ? [] : rest.eligibleToolTypeIds,
  }
}

// Same checks as the backend, so most mistakes are caught before sending. The backend still validates.
function validate() {
  const { amountType, amount, threshold, startDate, endDate } = form.value
  const problems = []
  if (!(amount > 0)) problems.push('Enter a discount amount greater than 0.')
  else if (amountType === 'percentage' && amount > 100) problems.push('A percentage cannot be more than 100.')
  if (!(threshold >= 1)) problems.push('The threshold must be at least 1.')
  if (!startDate || !endDate) problems.push('Choose a start date and an end date.')
  else if (startDate >= endDate) problems.push('The end date must be after the start date.')
  return problems
}

async function load() {
  try {
    const [types, discount] = await Promise.all([getToolTypes(), isEdit ? getDiscount(discountId) : null])
    toolTypes.value = types
    if (discount) form.value = fromDiscount(discount)
  } catch (error) {
    loadErrors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

async function submit() {
  errors.value = validate()
  if (errors.value.length) return

  saving.value = true
  try {
    const saved = isEdit
      ? await updateDiscount(discountId, requestBody())
      : await createDiscount(requestBody())
    router.push({ name: 'manager-discounts', query: { saved: saved.id } })
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <RouterLink class="back-link" :to="{ name: 'manager-discounts' }">← Back to discounts</RouterLink>

    <header class="page-header">
      <div>
        <h1>{{ isEdit ? `Edit discount #${discountId}` : 'New discount' }}</h1>
        <p>
          {{
            isEdit
              ? 'Changes only apply to future purchases; past payments keep their price.'
              : 'Customers get the discount once their activity reaches the threshold.'
          }}
        </p>
      </div>
    </header>

    <ErrorMessage :messages="loadErrors" />
    <p v-if="loading" class="muted" role="status">Loading…</p>

    <form v-else-if="!loadErrors.length" class="card" novalidate @submit.prevent="submit">
      <div class="form-field">
        <label for="discount-rule">Rule</label>
        <select id="discount-rule" v-model="form.ruleType">
          <option v-for="(label, value) in RULE_TYPES" :key="value" :value="value">{{ label }}</option>
        </select>
      </div>

      <fieldset class="form-field">
        <legend>Applies to</legend>
        <div class="choice">
          <input
            id="discount-rentals"
            v-model="form.appliesToWorkshop"
            type="radio"
            name="applies-to"
            :value="false"
            :disabled="fixedTarget === 'workshops'"
          />
          <label for="discount-rentals">Tool rentals</label>
        </div>
        <div class="choice">
          <input
            id="discount-workshops"
            v-model="form.appliesToWorkshop"
            type="radio"
            name="applies-to"
            :value="true"
            :disabled="fixedTarget === 'rentals'"
          />
          <label for="discount-workshops">Workshop registrations</label>
        </div>
        <p v-if="fixedTarget" class="form-hint">Set by the rule.</p>
      </fieldset>

      <fieldset v-if="!form.appliesToWorkshop" class="form-field">
        <legend>Eligible tool types</legend>
        <p class="form-hint">Leave all unchecked to include every tool type.</p>
        <div v-for="type in toolTypes" :key="type.id" class="choice">
          <input
            :id="`discount-type-${type.id}`"
            v-model="form.eligibleToolTypeIds"
            type="checkbox"
            :value="type.id"
          />
          <label :for="`discount-type-${type.id}`">{{ type.name }}</label>
        </div>
        <p v-if="!toolTypes.length" class="empty-state">No tool types exist yet.</p>
      </fieldset>

      <fieldset class="form-field">
        <legend>Discount</legend>
        <div class="choice">
          <input id="discount-percentage" v-model="form.amountType" type="radio" name="amount-type" value="percentage" />
          <label for="discount-percentage">Percentage off</label>
        </div>
        <div class="choice">
          <input id="discount-fixed" v-model="form.amountType" type="radio" name="amount-type" value="fixed" />
          <label for="discount-fixed">Fixed amount off</label>
        </div>
        <label for="discount-amount" class="amount-label">
          {{ form.amountType === 'percentage' ? 'Percentage (%)' : 'Amount ($)' }}
        </label>
        <input
          id="discount-amount"
          v-model.number="form.amount"
          type="number"
          min="0"
          :max="form.amountType === 'percentage' ? 100 : undefined"
          step="0.01"
          required
        />
      </fieldset>

      <div class="form-field">
        <label for="discount-threshold">Threshold</label>
        <input id="discount-threshold" v-model.number="form.threshold" type="number" min="1" step="1" required />
        <p class="form-hint">{{ thresholdHint }}</p>
      </div>

      <div class="dates">
        <div class="form-field">
          <label for="discount-start">Start date</label>
          <input id="discount-start" v-model="form.startDate" type="date" required />
        </div>
        <div class="form-field">
          <label for="discount-end">End date</label>
          <input id="discount-end" v-model="form.endDate" type="date" :min="form.startDate" required />
          <p class="form-hint">The discount stops at the start of this day.</p>
        </div>
      </div>

      <div class="form-field choice">
        <input id="discount-combinable" v-model="form.combinable" type="checkbox" />
        <label for="discount-combinable">Can be combined with other combinable discounts</label>
      </div>

      <ErrorMessage :messages="errors" />

      <div class="form-actions">
        <button type="submit" class="button" :disabled="saving">
          {{ saving ? 'Saving…' : isEdit ? 'Save changes' : 'Create discount' }}
        </button>
        <RouterLink class="button button-secondary" :to="{ name: 'manager-discounts' }">Cancel</RouterLink>
      </div>
    </form>
  </main>
</template>

<style scoped>
fieldset.form-field {
  padding: 0;
  border: 0;
}

.amount-label {
  margin-top: 0.75rem;
}

.dates {
  display: flex;
  flex-wrap: wrap;
  gap: 0 1.5rem;
}
</style>

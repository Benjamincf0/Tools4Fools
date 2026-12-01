<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import DiscountStatusBadge from '../../components/discounts/DiscountStatusBadge.vue'
import { getToolTypes } from '../../api/inventory'
import { RULE_TYPES, deleteDiscount, discountStatus, formatAmount, listDiscounts } from '../../services/discounts'
import { dayBefore, formatDate } from '../../utils/dates'

const TABS = [
  { status: 'ACTIVE', label: 'Active' },
  { status: 'SCHEDULED', label: 'Scheduled' },
  { status: 'ENDED', label: 'Ended' },
]

const route = useRoute()
const router = useRouter()

const discounts = ref([])
const toolTypeNames = ref({})
const loading = ref(false)
const errors = ref([])
const message = ref('')
// The discount whose Delete was clicked, waiting for Confirm or Cancel.
const confirmingId = ref(null)
const deleting = ref(false)

// The selected tab lives in the URL (?status=...), so reloads and the back button keep it.
const activeStatus = computed(() =>
  TABS.some((tab) => tab.status === route.query.status) ? route.query.status : 'ACTIVE',
)

function selectTab(status) {
  confirmingId.value = null
  router.replace({ query: { status } })
}

// Each discount with its status worked out from its dates.
const withStatus = computed(() =>
  discounts.value.map((discount) => ({ ...discount, status: discountStatus(discount) })),
)

function countFor(status) {
  return withStatus.value.filter((discount) => discount.status === status).length
}

const visibleDiscounts = computed(() =>
  withStatus.value
    .filter((discount) => discount.status === activeStatus.value)
    .sort((a, b) => a.startDate.localeCompare(b.startDate) || a.id - b.id),
)

const emptyText = computed(
  () =>
    ({
      ACTIVE: 'No discounts are running today.',
      SCHEDULED: 'No discounts are scheduled to start later.',
      ENDED: 'No discounts have ended yet.',
    })[activeStatus.value],
)

// Shown after the form saves and redirects here with ?saved=<id>.
const savedMessage = computed(() =>
  route.query.saved ? `Discount ${route.query.saved} was saved.` : '',
)

function appliesTo(discount) {
  if (discount.appliesToWorkshop) return 'Workshops'
  if (!discount.eligibleToolTypeIds.length) return 'Rentals of all tools'
  const names = discount.eligibleToolTypeIds.map((id) => toolTypeNames.value[id] ?? `Tool type ${id}`)
  return `Rentals of ${names.join(', ')}`
}

async function loadDiscounts() {
  loading.value = true
  errors.value = []
  try {
    const [loadedDiscounts, toolTypes] = await Promise.all([listDiscounts(), getToolTypes()])
    discounts.value = loadedDiscounts
    toolTypeNames.value = Object.fromEntries(toolTypes.map((type) => [type.id, type.name]))
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

async function confirmDelete(discount) {
  deleting.value = true
  errors.value = []
  message.value = ''
  try {
    const result = await deleteDiscount(discount.id)
    message.value = result.deleted
      ? `Discount ${discount.id} was deleted.`
      : `Discount ${discount.id} was already used, so it was ended today instead of deleted.`
    confirmingId.value = null
    await loadDiscounts()
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    deleting.value = false
  }
}

onMounted(loadDiscounts)
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Loyalty discounts</h1>
        <p>Discounts customers earn through recent activity, and bulk rental discounts.</p>
      </div>
      <RouterLink class="button" :to="{ name: 'manager-discount-new' }">New discount</RouterLink>
    </header>

    <p v-if="message || savedMessage" class="message message-success" role="status">
      {{ message || savedMessage }}
    </p>

    <section class="card">
      <div class="toolbar">
        <div class="tabs" role="tablist" aria-label="Discount status">
          <button
            v-for="tab in TABS"
            :id="`tab-${tab.status}`"
            :key="tab.status"
            type="button"
            role="tab"
            class="tab"
            :aria-selected="activeStatus === tab.status"
            aria-controls="discounts-panel"
            @click="selectTab(tab.status)"
          >
            {{ tab.label }} <span class="tab-count">{{ countFor(tab.status) }}</span>
          </button>
        </div>
      </div>

      <ErrorMessage :messages="errors" />

      <div id="discounts-panel" role="tabpanel" :aria-labelledby="`tab-${activeStatus}`">
        <p v-if="loading && !discounts.length" class="muted" role="status">Loading discounts…</p>

        <p v-else-if="!visibleDiscounts.length && !errors.length" class="empty-state">{{ emptyText }}</p>

        <div v-else-if="visibleDiscounts.length" class="table-wrapper">
          <table class="data-table">
            <caption>
              {{ visibleDiscounts.length }} {{ activeStatus.toLowerCase() }}
              {{ visibleDiscounts.length === 1 ? 'discount' : 'discounts' }}, earliest start first
            </caption>
            <thead>
              <tr>
                <th scope="col">Discount</th>
                <th scope="col">Rule</th>
                <th scope="col">Threshold</th>
                <th scope="col">Amount</th>
                <th scope="col">Applies to</th>
                <th scope="col">Dates</th>
                <th scope="col">Combinable</th>
                <th scope="col">Status</th>
                <th scope="col"><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="discount in visibleDiscounts" :key="discount.id">
                <th scope="row">#{{ discount.id }}</th>
                <td>{{ RULE_TYPES[discount.ruleType] ?? discount.ruleType }}</td>
                <td>{{ discount.threshold }}</td>
                <td>{{ formatAmount(discount) }}</td>
                <td>{{ appliesTo(discount) }}</td>
                <td>
                  {{ formatDate(discount.startDate) }} to {{ formatDate(dayBefore(discount.endDate)) }}
                </td>
                <td>{{ discount.combinable ? 'Yes' : 'No' }}</td>
                <td><DiscountStatusBadge :status="discount.status" /></td>
                <td>
                  <div v-if="confirmingId === discount.id" class="actions">
                    <button
                      type="button"
                      class="button button-danger button-small"
                      :disabled="deleting"
                      @click="confirmDelete(discount)"
                    >
                      {{ deleting ? 'Deleting…' : 'Confirm delete' }}
                    </button>
                    <button
                      type="button"
                      class="button button-secondary button-small"
                      :disabled="deleting"
                      @click="confirmingId = null"
                    >
                      Cancel
                    </button>
                  </div>
                  <div v-else class="actions">
                    <RouterLink
                      class="button button-secondary button-small"
                      :to="{ name: 'manager-discount-edit', params: { id: discount.id } }"
                    >
                      Edit<span class="visually-hidden"> discount {{ discount.id }}</span>
                    </RouterLink>
                    <button
                      type="button"
                      class="button button-danger button-small"
                      @click="confirmingId = discount.id"
                    >
                      Delete<span class="visually-hidden"> discount {{ discount.id }}</span>
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </main>
</template>

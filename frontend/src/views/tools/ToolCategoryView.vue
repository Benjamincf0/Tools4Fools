<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BreadcrumbNav from '../../components/common/BreadcrumbNav.vue'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import RentalDatePicker from '../../components/tools/RentalDatePicker.vue'
import {
  TOOL_CATEGORIES,
  categoryFromSlug,
  categorySlug,
  getToolTypes,
  isToolTypeAvailable,
  toolTypeImageUrl,
} from '../../services/tools'
import { useRentalDatesStore } from '../../stores/rentalDates'

const route = useRoute()
const dates = useRentalDatesStore()

// null when the URL names a category that doesn't exist.
const category = categoryFromSlug(route.params.category)
const label = category ? TOOL_CATEGORIES[category] : 'Unknown Category'

const toolTypes = ref([])
const loading = ref(Boolean(category))
const errors = ref(category ? [] : [`There is no "${route.params.category}" category.`])

// Tool type id -> 'available', 'unavailable' or 'failed'; missing while it is being checked.
const availability = ref({})

const AVAILABILITY_TEXT = {
  available: 'Available during selected dates',
  unavailable: 'Unavailable during selected dates',
  failed: 'Could not check availability',
}

const breadcrumbs = [{ label: 'Tools', to: { name: 'tools' } }, { label }]

// The backend lists every tool type, so this keeps the ones in this category, by name.
const toolTypesInCategory = computed(() =>
  toolTypes.value
    .filter((toolType) => toolType.category === category)
    .sort((a, b) => a.name.localeCompare(b.name)),
)

async function loadToolTypes() {
  try {
    toolTypes.value = await getToolTypes()
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

// Checks every tool type shown, again whenever the dates change.
watch([toolTypesInCategory, () => dates.startDate, () => dates.endDate], () => {
  // Answers for earlier dates land in the object that was replaced, so they are never shown.
  availability.value = {}
  const results = availability.value
  if (!dates.hasDates) return

  toolTypesInCategory.value.forEach(async ({ id }) => {
    try {
      const available = await isToolTypeAvailable(id, dates.startDate, dates.endDate)
      results[id] = available ? 'available' : 'unavailable'
    } catch {
      results[id] = 'failed'
    }
  })
})

function availabilityText(toolType) {
  if (!dates.hasDates) return 'Select dates to see availability'
  return AVAILABILITY_TEXT[availability.value[toolType.id]] ?? 'Checking availability…'
}

onMounted(() => {
  if (category) loadToolTypes()
})
</script>

<template>
  <main class="page">
    <BreadcrumbNav :items="breadcrumbs" />

    <header class="page-header">
      <div>
        <h1>{{ label }}</h1>
      </div>
      <RentalDatePicker v-if="category" />
    </header>

    <ErrorMessage :messages="errors" />
    <p v-if="loading" class="muted" role="status">Loading tools…</p>

    <template v-else-if="category && !errors.length">
      <p v-if="!toolTypesInCategory.length" class="empty-state">No tools in this category yet.</p>

      <ul v-else class="tile-grid">
        <li v-for="toolType in toolTypesInCategory" :key="toolType.id" class="tile">
          <img :src="toolTypeImageUrl(toolType)" alt="" />
          <span class="tile-title">{{ toolType.name }}</span>
          <span class="muted">${{ toolType.dailyRate.toFixed(2) }} / day</span>
          <span class="availability" :class="availability[toolType.id]">
            {{ availabilityText(toolType) }}
          </span>
          <RouterLink
            class="button button-small"
            :to="{
              name: 'tool-type',
              params: { category: categorySlug(toolType.category), id: toolType.id },
            }"
          >
            View<span class="visually-hidden"> {{ toolType.name }}</span>
          </RouterLink>
        </li>
      </ul>
    </template>
  </main>
</template>

<style scoped>
/* Keeps the View buttons in a row level when names take a different number of lines. */
.tile .button {
  margin-top: auto;
}

.availability {
  color: var(--color-text-muted);
  font-size: 0.9rem;
}

.availability.available {
  color: var(--color-success);
}

.availability.unavailable,
.availability.failed {
  color: var(--color-error);
}
</style>

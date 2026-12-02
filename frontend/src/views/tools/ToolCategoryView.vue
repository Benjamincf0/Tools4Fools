<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BreadcrumbNav from '../../components/common/BreadcrumbNav.vue'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import {
  TOOL_CATEGORIES,
  categoryFromSlug,
  categorySlug,
  getToolTypes,
  toolTypeImageUrl,
} from '../../services/tools'

const route = useRoute()

// null when the URL names a category that doesn't exist.
const category = categoryFromSlug(route.params.category)
const label = category ? TOOL_CATEGORIES[category] : 'Unknown category'

const toolTypes = ref([])
const loading = ref(Boolean(category))
const errors = ref(category ? [] : [`There is no "${route.params.category}" category.`])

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
          <RouterLink
            class="button button-small"
            :to="{
              name: 'tool-type',
              params: { category: categorySlug(toolType.category), id: toolType.id },
            }"
          >
            Rent<span class="visually-hidden"> {{ toolType.name }}</span>
          </RouterLink>
        </li>
      </ul>
    </template>
  </main>
</template>

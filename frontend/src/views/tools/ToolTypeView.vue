<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BreadcrumbNav from '../../components/common/BreadcrumbNav.vue'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import {
  TOOL_CATEGORIES,
  categorySlug,
  getToolType,
  toolTypeImageUrl,
} from '../../services/tools'

const route = useRoute()
const router = useRouter()

const toolType = ref(null)
const loading = ref(true)
const errors = ref([])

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
          <p>${{ toolType.dailyRate.toFixed(2) }} / day</p>
        </div>
      </header>

      <section class="card">
        <img class="tool-image" :src="toolTypeImageUrl(toolType)" :alt="toolType.name" />
      </section>
    </template>
  </main>
</template>

<style scoped>
.tool-image {
  display: block;
  max-width: 100%;
  max-height: 24rem;
  border-radius: 8px;
}
</style>

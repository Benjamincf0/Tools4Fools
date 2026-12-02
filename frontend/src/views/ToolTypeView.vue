<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import ErrorMessage from '../components/common/ErrorMessage.vue'
import { TOOL_CATEGORIES, getToolType, toolTypeImageUrl } from '../services/tools'

const route = useRoute()

const toolType = ref(null)
const loading = ref(true)
const errors = ref([])

async function loadToolType() {
  try {
    toolType.value = await getToolType(route.params.id)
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
    <ErrorMessage :messages="errors" />
    <p v-if="loading" class="muted" role="status">Loading tool…</p>

    <template v-if="toolType">
      <header class="page-header">
        <div>
          <h1>{{ toolType.name }}</h1>
          <p>{{ TOOL_CATEGORIES[toolType.category] ?? toolType.category }}</p>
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

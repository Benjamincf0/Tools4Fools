<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import ToolStatusBadge from '../../components/tools/ToolStatusBadge.vue'
import { formatCondition, listToolsForInspection } from '../../services/tools'

const TABS = [
  { status: 'AWAITING_INSPECTION', label: 'Awaiting inspection' },
  { status: 'UNDER_REPAIR', label: 'Under repair' },
]

const route = useRoute()
const router = useRouter()

const tools = ref([])
const loading = ref(false)
const errors = ref([])
const search = ref('')

// The selected tab lives in the URL (?status=...), so reloads and the back button keep it.
const activeStatus = computed(() =>
  TABS.some((tab) => tab.status === route.query.status) ? route.query.status : 'AWAITING_INSPECTION',
)

function selectTab(status) {
  router.replace({ query: { status } })
}

function countFor(status) {
  return tools.value.filter((tool) => tool.status === status).length
}

// Matches the serial number or the tool type.
const visibleTools = computed(() => {
  const term = search.value.trim().toLowerCase()
  return tools.value.filter(
    (tool) =>
      tool.status === activeStatus.value &&
      (!term ||
        tool.serialNumber.toLowerCase().includes(term) ||
        tool.toolTypeName.toLowerCase().includes(term)),
  )
})

const caption = computed(() => {
  const count = visibleTools.value.length
  const label = activeStatus.value === 'AWAITING_INSPECTION' ? 'awaiting inspection' : 'under repair'
  return `${count} ${count === 1 ? 'tool' : 'tools'} ${label}`
})

const emptyText = computed(() => {
  if (search.value.trim()) return 'No tools match your search.'
  return activeStatus.value === 'AWAITING_INSPECTION'
    ? 'No tools are waiting for inspection.'
    : 'No tools are under repair.'
})

// Set by the verify page when it redirects here after saving.
const successMessage = computed(() => {
  const { verified, result } = route.query
  if (!verified) return ''
  return result === 'passed'
    ? `Tool ${verified} passed inspection and is back in circulation.`
    : `Tool ${verified} failed inspection and stays under repair.`
})

// One request loads both tabs, so the counts are always up to date.
async function loadTools() {
  loading.value = true
  errors.value = []
  try {
    tools.value = await listToolsForInspection()
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    loading.value = false
  }
}

onMounted(loadTools)
</script>

<template>
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Tool inspection</h1>
        <p>Check returned tools and tools under repair before they can be rented again.</p>
      </div>
      <button type="button" class="button button-secondary" :disabled="loading" @click="loadTools">
        {{ loading ? 'Refreshing…' : 'Refresh' }}
      </button>
    </header>

    <p v-if="successMessage" class="message message-success" role="status">{{ successMessage }}</p>

    <section class="card">
      <div class="toolbar">
        <div class="tabs" role="tablist" aria-label="Tool status">
          <button
            v-for="tab in TABS"
            :id="`tab-${tab.status}`"
            :key="tab.status"
            type="button"
            role="tab"
            class="tab"
            :aria-selected="activeStatus === tab.status"
            aria-controls="tools-panel"
            @click="selectTab(tab.status)"
          >
            {{ tab.label }} <span class="tab-count">{{ countFor(tab.status) }}</span>
          </button>
        </div>

        <div class="search">
          <label for="tool-search">Search</label>
          <input
            id="tool-search"
            v-model="search"
            type="search"
            placeholder="Serial number or tool type"
            autocomplete="off"
          />
        </div>
      </div>

      <ErrorMessage :messages="errors" />

      <div id="tools-panel" role="tabpanel" :aria-labelledby="`tab-${activeStatus}`">
        <p v-if="loading && !tools.length" class="muted" role="status">Loading tools…</p>

        <p v-else-if="!visibleTools.length && !errors.length" class="empty-state">{{ emptyText }}</p>

        <div v-else-if="visibleTools.length" class="table-wrapper">
          <table class="data-table">
            <caption>{{ caption }}</caption>
            <thead>
              <tr>
                <th scope="col">Tool</th>
                <th scope="col">Type</th>
                <th scope="col">Serial number</th>
                <th scope="col">Condition</th>
                <th scope="col">Status</th>
                <th scope="col"><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="tool in visibleTools" :key="tool.id">
                <th scope="row">#{{ tool.id }}</th>
                <td>{{ tool.toolTypeName }}</td>
                <td>{{ tool.serialNumber }}</td>
                <td>{{ formatCondition(tool.condition) }}</td>
                <td><ToolStatusBadge :status="tool.status" /></td>
                <td>
                  <div class="actions">
                    <RouterLink
                      class="button button-small"
                      :to="{ name: 'employee-tool-verify', params: { id: tool.id } }"
                    >
                      Verify<span class="visually-hidden"> {{ tool.serialNumber }}</span>
                    </RouterLink>
                    <RouterLink
                      class="button button-secondary button-small"
                      :to="{ name: 'employee-tool-history', params: { id: tool.id } }"
                    >
                      History<span class="visually-hidden"> of {{ tool.serialNumber }}</span>
                    </RouterLink>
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

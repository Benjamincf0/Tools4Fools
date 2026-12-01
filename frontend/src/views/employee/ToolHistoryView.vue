<script setup>
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import ToolStatusBadge from '../../components/tools/ToolStatusBadge.vue'
import { useToolWithNotes } from '../../composables/useToolWithNotes'
import { INSPECTION_STATUSES, formatCondition } from '../../services/tools'
import { formatDate } from '../../utils/dates'

const route = useRoute()
const toolId = route.params.id
const { tool, notes, loading, loadErrors } = useToolWithNotes(toolId)

const canVerify = computed(() => INSPECTION_STATUSES.includes(tool.value?.status))
</script>

<template>
  <main class="page">
    <RouterLink class="back-link" :to="{ name: 'employee-tools' }">← Back to tool inspection</RouterLink>

    <ErrorMessage :messages="loadErrors" />
    <p v-if="loading" class="muted" role="status">Loading history…</p>

    <template v-if="tool">
      <header class="page-header">
        <div>
          <h1>History of tool #{{ tool.id }}</h1>
          <p>
            {{ tool.toolTypeName }} · serial {{ tool.serialNumber }} · condition
            {{ formatCondition(tool.condition) }} · <ToolStatusBadge :status="tool.status" />
          </p>
        </div>
        <RouterLink
          v-if="canVerify"
          class="button"
          :to="{ name: 'employee-tool-verify', params: { id: tool.id } }"
        >
          Verify tool
        </RouterLink>
      </header>

      <section class="card">
        <p v-if="!notes.length" class="empty-state">No notes recorded yet.</p>

        <div v-else class="table-wrapper">
          <table class="data-table">
            <caption>
              Condition notes recorded at checkout, return and inspection, newest first
            </caption>
            <thead>
              <tr>
                <th scope="col">Date</th>
                <th scope="col">Condition</th>
                <th scope="col">Notes</th>
                <th scope="col">Recorded by</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="note in notes" :key="note.id">
                <th scope="row">{{ formatDate(note.date) }}</th>
                <td>{{ formatCondition(note.conditionObserved) }}</td>
                <td>{{ note.contents || '—' }}</td>
                <td>{{ note.authorUsername ?? `Employee #${note.authorId}` }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </main>
</template>

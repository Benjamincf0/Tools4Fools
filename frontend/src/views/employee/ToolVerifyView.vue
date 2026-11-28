<script setup>
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ErrorMessage from '../../components/common/ErrorMessage.vue'
import ToolStatusBadge from '../../components/tools/ToolStatusBadge.vue'
import { useToolWithNotes } from '../../composables/useToolWithNotes'
import { INSPECTION_STATUSES, TOOL_CONDITIONS, formatCondition, verifyTool } from '../../services/tools'
import { formatDate } from '../../utils/dates'

const route = useRoute()
const router = useRouter()
const toolId = route.params.id
const { tool, notes, loading, loadErrors } = useToolWithNotes(toolId)

const condition = ref('')
const passed = ref(true)
const reason = ref('')
const errors = ref([])
const saving = ref(false)

// Start at the condition recorded at the return, so the employee only changes what differs.
watch(tool, (loaded) => {
  condition.value = loaded?.condition ?? 'GOOD'
})

const canVerify = computed(() => INSPECTION_STATUSES.includes(tool.value?.status))
// The most recent note usually explains why the tool is here, e.g. the repair reason from the return.
const latestNote = computed(() => notes.value[0] ?? null)

// Same checks as the backend, so most mistakes are caught before sending. The backend still validates.
function validate() {
  const problems = []
  if (!condition.value) problems.push('Choose the condition of the tool.')
  if (!passed.value && !reason.value.trim()) problems.push('Enter the reason the tool failed inspection.')
  if (passed.value && condition.value === 'DAMAGED') {
    problems.push('A damaged tool cannot pass inspection. Choose another condition or mark it as failed.')
  }
  return problems
}

async function submit() {
  errors.value = validate()
  if (errors.value.length) return

  saving.value = true
  try {
    await verifyTool(toolId, { condition: condition.value, passed: passed.value, notes: reason.value.trim() })
    router.push({
      name: 'employee-tools',
      // A failed tool is now under repair, so open that tab; a passed one has left the list.
      query: {
        status: passed.value ? tool.value.status : 'UNDER_REPAIR',
        verified: toolId,
        result: passed.value ? 'passed' : 'failed',
      },
    })
  } catch (error) {
    errors.value = error.messages ?? [error.message]
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <main class="page">
    <RouterLink class="back-link" :to="{ name: 'employee-tools' }">← Back to tool inspection</RouterLink>

    <header class="page-header">
      <div>
        <h1>Verify tool #{{ toolId }}</h1>
        <p>Inspect the tool and decide whether it can be rented again.</p>
      </div>
      <RouterLink class="button button-secondary" :to="{ name: 'employee-tool-history', params: { id: toolId } }">
        View history
      </RouterLink>
    </header>

    <ErrorMessage :messages="loadErrors" />
    <p v-if="loading" class="muted" role="status">Loading tool…</p>

    <template v-if="tool">
      <section class="card" aria-labelledby="tool-summary-heading">
        <h2 id="tool-summary-heading" class="visually-hidden">Tool</h2>
        <p>
          <strong>{{ tool.toolTypeName }}</strong> · serial {{ tool.serialNumber }} ·
          <ToolStatusBadge :status="tool.status" />
        </p>
        <p v-if="latestNote" class="latest-note">
          Last note ({{ formatDate(latestNote.date) }}, {{ latestNote.authorUsername ?? 'unknown employee' }}):
          {{ formatCondition(latestNote.conditionObserved) }}<template v-if="latestNote.contents"> —
            “{{ latestNote.contents }}”</template>
        </p>
        <p v-else class="muted">No notes recorded for this tool yet.</p>
      </section>

      <section v-if="!canVerify" class="card">
        <p class="message message-warning" role="status">
          Only tools awaiting inspection or under repair can be verified. This tool is
          {{ tool.status === 'IN_CIRCULATION' ? 'already in circulation' : 'removed from inventory' }}.
        </p>
      </section>

      <form v-else class="card" novalidate @submit.prevent="submit">
        <div class="form-field">
          <label for="verify-condition">Condition</label>
          <select id="verify-condition" v-model="condition" required>
            <option v-for="option in TOOL_CONDITIONS" :key="option" :value="option">
              {{ formatCondition(option) }}
            </option>
          </select>
        </div>

        <fieldset class="form-field result-field">
          <legend>Result</legend>
          <div class="radio">
            <input id="verify-passed" v-model="passed" type="radio" name="result" :value="true" />
            <label for="verify-passed">Passed: put it back in circulation</label>
          </div>
          <div class="radio">
            <input id="verify-failed" v-model="passed" type="radio" name="result" :value="false" />
            <label for="verify-failed">Failed: keep it under repair</label>
          </div>
        </fieldset>

        <div class="form-field">
          <label for="verify-notes">{{ passed ? 'Notes (optional)' : 'Reason (required)' }}</label>
          <textarea id="verify-notes" v-model="reason" rows="3" :required="!passed"></textarea>
        </div>

        <ErrorMessage :messages="errors" />

        <div class="form-actions">
          <button type="submit" class="button" :disabled="saving">
            {{ saving ? 'Saving…' : 'Save inspection' }}
          </button>
          <RouterLink class="button button-secondary" :to="{ name: 'employee-tools' }">Cancel</RouterLink>
        </div>
      </form>
    </template>
  </main>
</template>

<style scoped>
.latest-note {
  margin-top: 0.75rem;
  color: var(--color-text-muted);
}

.result-field {
  padding: 0;
  border: 0;
}

.radio {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin: 0.35rem 0;
}

.radio input {
  width: 1.1rem;
  height: 1.1rem;
  accent-color: var(--color-primary);
}

.radio label {
  margin: 0;
  font-weight: 400;
}

.message-warning {
  margin: 0;
}
</style>

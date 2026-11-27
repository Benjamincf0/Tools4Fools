<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  createTool,
  createToolType,
  deleteTool,
  deleteToolType,
  getTools,
  getToolTypes,
  updateTool,
  updateToolType,
} from '../api/inventory'

// Must match the backend's ToolStatus and ToolCondition enums.
const STATUSES = ['IN_CIRCULATION', 'AWAITING_INSPECTION', 'UNDER_REPAIR', 'REMOVED']
const CONDITIONS = ['NEW', 'GOOD', 'FAIR', 'POOR', 'DAMAGED']

const toolTypes = ref([])
const tools = ref([])
const loading = ref(true) // true until the first load finishes
const busy = ref(false) // true while a create/update/delete is in progress, to disable buttons
const error = ref('')
const success = ref('')
const statusFilter = ref('') // '' hides removed tools, 'ALL' shows every tool

// The id being edited, or null when the form adds a new item.
const editingTypeId = ref(null)
const typeForm = ref(emptyTypeForm())
const editingToolId = ref(null)
const toolForm = ref(emptyToolForm())

// Tools shown in the table, recomputed whenever the list or the filter changes.
const filteredTools = computed(() => {
  if (statusFilter.value === 'ALL') return tools.value
  if (!statusFilter.value) return tools.value.filter((t) => t.status !== 'REMOVED')
  return tools.value.filter((t) => t.status === statusFilter.value)
})

// Tools are taken out of circulation with the Remove button, so the form only offers Removed
// when editing a tool that is already removed (e.g. to put it back).
const formStatuses = computed(() =>
  STATUSES.filter((s) => s !== 'REMOVED' || toolForm.value.status === 'REMOVED'),
)

function emptyTypeForm() {
  return { name: '', dailyRate: 0, requiresCertification: false }
}

function emptyToolForm() {
  return { typeId: '', serialNumber: '', status: 'IN_CIRCULATION', condition: 'NEW' }
}

// Turns enum values like UNDER_REPAIR into "Under repair".
function label(value) {
  if (!value) return '—'
  const text = value.toLowerCase().replaceAll('_', ' ')
  return text.charAt(0).toUpperCase() + text.slice(1)
}

// Fetches both lists in parallel.
async function loadInventory() {
  try {
    // The leading ; stops this line from joining the previous one (no semicolons in this codebase).
    ;[toolTypes.value, tools.value] = await Promise.all([getToolTypes(), getTools()])
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

// Runs a create/update/delete, shows the result, and reloads both tables.
async function run(action, message) {
  error.value = ''
  success.value = ''
  busy.value = true
  try {
    await action()
    success.value = message
    await loadInventory()
    return true
  } catch (e) {
    error.value = e.message
    return false
  } finally {
    busy.value = false
  }
}

// Fills the form with a row's values and switches it to edit mode.
function editType(type) {
  editingTypeId.value = type.id
  typeForm.value = {
    name: type.name,
    dailyRate: type.dailyRate,
    requiresCertification: type.requiresCertification,
  }
}

function resetTypeForm() {
  editingTypeId.value = null
  typeForm.value = emptyTypeForm()
}

// Creates or updates depending on whether a row is being edited.
async function saveType() {
  const id = editingTypeId.value
  const ok = await run(
    () => (id ? updateToolType(id, typeForm.value) : createToolType(typeForm.value)),
    id ? 'Tool type updated.' : 'Tool type added.',
  )
  if (ok) resetTypeForm()
}

async function removeType(type) {
  if (!confirm(`Delete tool type "${type.name}"?`)) return
  const ok = await run(() => deleteToolType(type.id), 'Tool type deleted.')
  // Clear the form if it was editing the row that was just deleted.
  if (ok && editingTypeId.value === type.id) resetTypeForm()
}

function editTool(tool) {
  editingToolId.value = tool.id
  toolForm.value = {
    typeId: tool.typeId,
    serialNumber: tool.serialNumber,
    status: tool.status,
    condition: tool.condition,
  }
}

function resetToolForm() {
  editingToolId.value = null
  toolForm.value = emptyToolForm()
}

async function saveTool() {
  const id = editingToolId.value
  const ok = await run(
    () => (id ? updateTool(id, toolForm.value) : createTool(toolForm.value)),
    id ? 'Tool updated.' : 'Tool added.',
  )
  if (ok) resetToolForm()
}

async function removeTool(tool) {
  if (
    !confirm(
      `Remove tool "${tool.serialNumber}" from circulation? It is kept as Removed for records.`,
    )
  )
    return
  const ok = await run(() => deleteTool(tool.id), 'Tool removed from circulation.')
  if (ok && editingToolId.value === tool.id) resetToolForm()
}

onMounted(loadInventory)
</script>

<template>
  <main>
    <h1>Inventory</h1>

    <p v-if="error" class="message error" role="alert">{{ error }}</p>
    <p v-if="success" class="message success" role="status">{{ success }}</p>

    <p v-if="loading">Loading inventory…</p>

    <template v-else>
      <section aria-labelledby="types-heading">
        <h2 id="types-heading">Tool types</h2>

        <!-- Same form for adding and editing; editingTypeId decides which. -->
        <form @submit.prevent="saveType">
          <h3>{{ editingTypeId ? 'Edit tool type' : 'Add tool type' }}</h3>
          <label>
            Name
            <input v-model.trim="typeForm.name" required />
          </label>
          <label>
            Daily rate ($)
            <input v-model.number="typeForm.dailyRate" type="number" min="0" step="0.01" required />
          </label>
          <label class="checkbox">
            <input v-model="typeForm.requiresCertification" type="checkbox" />
            Requires workshop certification
          </label>
          <div class="actions">
            <button type="submit" :disabled="busy">{{ editingTypeId ? 'Save' : 'Add' }}</button>
            <button v-if="editingTypeId" type="button" @click="resetTypeForm">Cancel</button>
          </div>
        </form>

        <p v-if="toolTypes.length === 0">No tool types yet.</p>
        <div v-else class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Daily rate</th>
                <th>Certification</th>
                <!-- Header text only read by screen readers. -->
                <th><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="type in toolTypes" :key="type.id">
                <td>{{ type.name }}</td>
                <td>${{ type.dailyRate.toFixed(2) }}</td>
                <td>{{ type.requiresCertification ? 'Required' : 'Not required' }}</td>
                <td class="row-actions">
                  <button type="button" :disabled="busy" @click="editType(type)">Edit</button>
                  <button type="button" class="danger" :disabled="busy" @click="removeType(type)">
                    Delete
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section aria-labelledby="tools-heading">
        <h2 id="tools-heading">Tools</h2>

        <p v-if="toolTypes.length === 0">Add a tool type before adding tools.</p>
        <form v-else @submit.prevent="saveTool">
          <h3>{{ editingToolId ? 'Edit tool' : 'Add tool' }}</h3>
          <label>
            Tool type
            <!-- .number sends typeId as a number, as the backend expects. -->
            <select v-model.number="toolForm.typeId" required>
              <option value="" disabled>Select a type</option>
              <option v-for="type in toolTypes" :key="type.id" :value="type.id">
                {{ type.name }}
              </option>
            </select>
          </label>
          <label>
            Serial number
            <input v-model.trim="toolForm.serialNumber" required />
          </label>
          <label>
            Status
            <select v-model="toolForm.status">
              <option v-for="s in formStatuses" :key="s" :value="s">{{ label(s) }}</option>
            </select>
          </label>
          <label>
            Condition
            <select v-model="toolForm.condition">
              <option v-for="c in CONDITIONS" :key="c" :value="c">{{ label(c) }}</option>
            </select>
          </label>
          <div class="actions">
            <button type="submit" :disabled="busy">{{ editingToolId ? 'Save' : 'Add' }}</button>
            <button v-if="editingToolId" type="button" @click="resetToolForm">Cancel</button>
          </div>
        </form>

        <label class="filter">
          Filter by status
          <select v-model="statusFilter">
            <option value="">All except removed</option>
            <option value="ALL">All</option>
            <option v-for="s in STATUSES" :key="s" :value="s">{{ label(s) }}</option>
          </select>
        </label>

        <p v-if="filteredTools.length === 0">No tools to show.</p>
        <div v-else class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Serial number</th>
                <th>Type</th>
                <th>Status</th>
                <th>Condition</th>
                <th><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="tool in filteredTools" :key="tool.id">
                <td>{{ tool.serialNumber }}</td>
                <td>{{ tool.toolTypeName }}</td>
                <td>{{ label(tool.status) }}</td>
                <td>{{ label(tool.condition) }}</td>
                <td class="row-actions">
                  <button type="button" :disabled="busy" @click="editTool(tool)">Edit</button>
                  <button
                    v-if="tool.status !== 'REMOVED'"
                    type="button"
                    class="danger"
                    :disabled="busy"
                    @click="removeTool(tool)"
                  >
                    Remove
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </main>
</template>

<style scoped>
main {
  max-width: 60rem;
  margin: 0 auto;
  padding: 1.5rem 1rem;
}

section {
  margin-top: 2rem;
}

form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.75rem 1rem;
  margin-bottom: 1rem;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

form h3 {
  width: 100%;
  margin: 0;
  font-size: 1rem;
}

label {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  font-weight: 600;
}

label.checkbox {
  flex-direction: row;
  align-items: center;
}

input:not([type='checkbox']),
select {
  padding: 0.5rem;
  border: 1px solid #9ca3af;
  border-radius: 6px;
  font: inherit;
}

button {
  padding: 0.5rem 0.9rem;
  border: 0;
  border-radius: 6px;
  background: #174a6e;
  color: white;
  font: inherit;
  cursor: pointer;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

button.danger {
  background: #b42318;
}

.actions,
.row-actions {
  display: flex;
  gap: 0.5rem;
}

.filter {
  margin-bottom: 0.75rem;
  max-width: 16rem;
}

/* Lets wide tables scroll sideways on narrow screens. */
.table-wrap {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 0.5rem;
  border-bottom: 1px solid var(--color-border);
  text-align: left;
}

.message {
  padding: 0.75rem;
  border-radius: 6px;
}

.error {
  background: #fde8e8;
  color: #8a1c1c;
}

.success {
  background: #e3f4e8;
  color: #1d5b33;
}

/* Hidden on screen but still read by screen readers. */
.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
}
</style>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import {
  createTool,
  createToolType,
  deleteTool,
  deleteToolType,
  getTools,
  getToolTypes,
  updateTool,
  updateToolType,
  uploadToolTypeImage,
} from '../api/inventory'
import ToolStatusBadge from '../components/tools/ToolStatusBadge.vue'
import { DEFAULT_IMAGE_NAME, TOOL_CATEGORIES } from '../services/tools'

// Must match the backend's ToolStatus and ToolCondition enums.
const STATUSES = ['IN_CIRCULATION', 'AWAITING_INSPECTION', 'UNDER_REPAIR', 'REMOVED']
const CONDITIONS = ['NEW', 'GOOD', 'FAIR', 'POOR', 'DAMAGED']
// Must match the backend's ImageStorageService checks: PNG only, at most 5 MB.
const MAX_IMAGE_BYTES = 5 * 1024 * 1024
// Must match the backend's ToolTypeService.MAX_DESCRIPTION_LENGTH.
const MAX_DESCRIPTION_LENGTH = 2000

const toolTypes = ref([])
const tools = ref([])
const loading = ref(true) // true until the first load finishes
const busy = ref(false) // true while a create/update/delete is in progress, to disable buttons
const error = ref('')
const success = ref('')
const messageArea = ref(null) // wraps the messages, to scroll them into view
const statusFilter = ref('') // '' hides removed tools, 'ALL' shows every tool

// Each form stays hidden until Add or Edit is clicked.
const typeFormOpen = ref(false)
const toolFormOpen = ref(false)
const typeFormEl = ref(null)
const toolFormEl = ref(null)

// The id being edited, or null when the form adds a new item.
const editingTypeId = ref(null)
const typeForm = ref(emptyTypeForm())
const editingToolId = ref(null)
const toolForm = ref(emptyToolForm())

// The tool type's current image, and a newly picked file that is uploaded when the form is saved.
const savedImageName = ref(null)
const pickedImage = ref(null)
const imageInput = ref(null) // the hidden <input type="file"> the Change button opens
const imageName = computed(
  () => pickedImage.value?.name ?? savedImageName.value ?? DEFAULT_IMAGE_NAME,
)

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
  return {
    name: '',
    dailyRate: '',
    requiresCertification: false,
    category: 'OTHER',
    description: '',
  }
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
    showMessage()
  }
}

// The messages are above the forms, so on a small screen they can be scrolled out of view.
async function showMessage() {
  await nextTick()
  messageArea.value?.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
}

// Opens a form and scrolls to it, since Edit can be clicked far down a table.
async function openForm(open, formEl) {
  open.value = true
  await nextTick()
  formEl.value?.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
}

function addType() {
  resetTypeForm()
  openForm(typeFormOpen, typeFormEl)
}

// Fills the form with a row's values and switches it to edit mode.
function editType(type) {
  editingTypeId.value = type.id
  typeForm.value = {
    name: type.name,
    dailyRate: type.dailyRate,
    requiresCertification: type.requiresCertification,
    category: type.category,
    description: type.description ?? '', // null when there is none
  }
  savedImageName.value = type.imageName
  pickedImage.value = null
  openForm(typeFormOpen, typeFormEl)
}

// Closes the form and clears it.
function resetTypeForm() {
  typeFormOpen.value = false
  editingTypeId.value = null
  typeForm.value = emptyTypeForm()
  savedImageName.value = null
  pickedImage.value = null
}

// Keeps the file the manager picked; it is uploaded when the form is saved.
function pickImage(event) {
  const file = event.target.files[0]
  // Clearing the input lets the same file be picked again after an error.
  event.target.value = ''
  if (!file) return
  if (file.size > MAX_IMAGE_BYTES) {
    success.value = ''
    error.value = 'Image must be 5 MB or smaller.'
    return
  }
  error.value = ''
  pickedImage.value = file
}

// Creates or updates depending on whether a row is being edited, then uploads a newly picked image.
async function saveType() {
  const id = editingTypeId.value
  const ok = await run(
    async () => {
      const saved = id
        ? await updateToolType(id, typeForm.value)
        : await createToolType(typeForm.value)
      // The tool type now exists, so if the upload fails, saving again updates it instead of
      // trying to add it a second time.
      editingTypeId.value = saved.id
      if (pickedImage.value) await uploadToolTypeImage(saved.id, pickedImage.value)
    },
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

function addTool() {
  resetToolForm()
  openForm(toolFormOpen, toolFormEl)
}

function editTool(tool) {
  editingToolId.value = tool.id
  toolForm.value = {
    typeId: tool.typeId,
    serialNumber: tool.serialNumber,
    status: tool.status,
    condition: tool.condition,
  }
  openForm(toolFormOpen, toolFormEl)
}

function resetToolForm() {
  toolFormOpen.value = false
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
  <main class="page">
    <header class="page-header">
      <div>
        <h1>Inventory</h1>
        <p>Add, edit and remove tool types and the tools of each type.</p>
      </div>
    </header>

    <div ref="messageArea">
      <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
      <p v-if="success" class="message message-success" role="status">{{ success }}</p>
    </div>

    <p v-if="loading" class="muted" role="status">Loading inventory…</p>

    <template v-else>
      <section class="card" aria-labelledby="types-heading">
        <h2 id="types-heading">Tool types</h2>

        <!-- Same form for adding and editing; editingTypeId decides which. -->
        <button v-if="!typeFormOpen" type="button" class="button add-button" @click="addType">
          Add tool type
        </button>
        <form v-else ref="typeFormEl" class="type-form" @submit.prevent="saveType">
          <h3>{{ editingTypeId ? 'Edit tool type' : 'Add tool type' }}</h3>
          <div class="type-fields">
            <label>
              Name
              <input v-model.trim="typeForm.name" required />
            </label>
            <label>
              Daily rate ($)
              <input
                v-model.number="typeForm.dailyRate"
                type="number"
                min="0.01"
                step="0.01"
                required
              />
            </label>
            <label>
              Category
              <select v-model="typeForm.category">
                <option v-for="(text, value) in TOOL_CATEGORIES" :key="value" :value="value">
                  {{ text }}
                </option>
              </select>
            </label>
            <!-- The name is read-only: Change opens the file picker, and the file is uploaded on save. -->
            <div class="image-field">
              <label for="type-image-name">Image</label>
              <div class="image-picker">
                <input id="type-image-name" :value="imageName" readonly />
                <button
                  type="button"
                  class="button button-secondary button-small"
                  :disabled="busy"
                  @click="imageInput.click()"
                >
                  Change<span class="visually-hidden"> image</span>
                </button>
              </div>
              <input
                ref="imageInput"
                type="file"
                accept="image/png"
                class="visually-hidden"
                tabindex="-1"
                aria-hidden="true"
                @change="pickImage"
              />
            </div>
          </div>
          <!-- Plain text; newlines are kept and shown on the tool type's page. -->
          <label class="description-field">
            Description
            <textarea
              v-model="typeForm.description"
              rows="5"
              :maxlength="MAX_DESCRIPTION_LENGTH"
            ></textarea>
          </label>
          <label class="checkbox">
            <input v-model="typeForm.requiresCertification" type="checkbox" />
            Requires workshop certification
          </label>
          <div class="actions">
            <button type="submit" class="button" :disabled="busy">
              {{ editingTypeId ? 'Save' : 'Add' }}
            </button>
            <button type="button" class="button button-secondary" @click="resetTypeForm">
              Cancel
            </button>
          </div>
        </form>

        <p v-if="toolTypes.length === 0" class="empty-state">No tool types yet.</p>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Category</th>
                <th scope="col">Image</th>
                <th scope="col">Daily rate</th>
                <th scope="col">Certification</th>
                <!-- Header text only read by screen readers. -->
                <th scope="col"><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="type in toolTypes" :key="type.id">
                <td>{{ type.name }}</td>
                <td>{{ TOOL_CATEGORIES[type.category] ?? type.category }}</td>
                <td :class="{ muted: !type.imageName }">{{ type.imageName ?? DEFAULT_IMAGE_NAME }}</td>
                <td>${{ type.dailyRate.toFixed(2) }}</td>
                <td>{{ type.requiresCertification ? 'Required' : 'Not required' }}</td>
                <td>
                  <div class="actions">
                    <RouterLink
                      class="button button-secondary button-small"
                      :to="{
                        name: 'tool-type',
                        params: { category: type.category.toLowerCase(), id: type.id },
                      }"
                    >
                      View<span class="visually-hidden"> {{ type.name }}</span>
                    </RouterLink>
                    <button
                      type="button"
                      class="button button-secondary button-small"
                      :disabled="busy"
                      @click="editType(type)"
                    >
                      Edit
                    </button>
                    <button
                      type="button"
                      class="button button-danger button-small"
                      :disabled="busy"
                      @click="removeType(type)"
                    >
                      Delete
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="card" aria-labelledby="tools-heading">
        <h2 id="tools-heading">Tools</h2>

        <p v-if="toolTypes.length === 0" class="empty-state">Add a tool type before adding tools.</p>
        <button
          v-else-if="!toolFormOpen"
          type="button"
          class="button add-button"
          @click="addTool"
        >
          Add tool
        </button>
        <form v-else ref="toolFormEl" @submit.prevent="saveTool">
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
            <button type="submit" class="button" :disabled="busy">
              {{ editingToolId ? 'Save' : 'Add' }}
            </button>
            <button type="button" class="button button-secondary" @click="resetToolForm">
              Cancel
            </button>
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

        <p v-if="filteredTools.length === 0" class="empty-state">No tools to show.</p>
        <div v-else class="table-wrapper">
          <table class="data-table">
            <thead>
              <tr>
                <th scope="col">Serial number</th>
                <th scope="col">Type</th>
                <th scope="col">Status</th>
                <th scope="col">Condition</th>
                <th scope="col"><span class="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="tool in filteredTools" :key="tool.id">
                <td>{{ tool.serialNumber }}</td>
                <td>{{ tool.toolTypeName }}</td>
                <td><ToolStatusBadge :status="tool.status" /></td>
                <td>{{ label(tool.condition) }}</td>
                <td>
                  <div class="actions">
                    <button
                      type="button"
                      class="button button-secondary button-small"
                      :disabled="busy"
                      @click="editTool(tool)"
                    >
                      Edit
                    </button>
                    <button
                      v-if="tool.status !== 'REMOVED'"
                      type="button"
                      class="button button-danger button-small"
                      :disabled="busy"
                      @click="removeTool(tool)"
                    >
                      Remove
                    </button>
                  </div>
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
section + section {
  margin-top: 1.5rem;
}

section h2 {
  margin-bottom: 1rem;
  font-size: 1.2rem;
}

/* Add/edit forms: fields side by side, wrapping on narrow screens. */
form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.75rem 1rem;
  margin-bottom: 1.25rem;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-background);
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

label.checkbox input {
  width: 1.1rem;
  height: 1.1rem;
  accent-color: var(--color-primary);
}

input:not([type='checkbox']),
select,
textarea {
  padding: 0.5rem;
  border: 1px solid var(--color-input-border);
  border-radius: 6px;
  background: var(--color-surface);
  color: var(--color-text);
  font: inherit;
}

/* Wider than the other forms (components.css), so all four fields fit on one line. */
.card:not(.login-form) > form.type-form {
  max-width: none;
}

.type-fields {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr) minmax(0, 1.8fr) minmax(0, 2.4fr);
  gap: 0.75rem 1rem;
  width: 100%;
}

.type-fields input:not([type='file']),
.type-fields select {
  width: 100%;
  min-width: 0;
}

.description-field {
  width: 100%;
}

.description-field textarea {
  width: 100%;
  resize: vertical;
}

@media (max-width: 760px) {
  .type-fields {
    grid-template-columns: minmax(0, 1fr);
  }
}

.image-field {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.image-field > label {
  display: block;
}

.image-picker {
  display: flex;
  gap: 0.5rem;
}

/* Read-only: shows which file will be used, but can't be typed in. */
.image-picker input[readonly] {
  background: var(--color-background);
  color: var(--color-text-muted);
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

/* On its own line, below the section heading. */
.add-button {
  display: block;
  margin-bottom: 1.25rem;
}

.filter {
  max-width: 16rem;
  margin-bottom: 0.75rem;
}
</style>

<script setup>
import { TOOL_CONDITIONS } from '../../services/rentals'

// One tool's condition entry for checkout or return, bound with v-model:entry to
// {toolId, condition, notes, needsRepair}.
const props = defineProps({
  tool: { type: Object, required: true },
  showRepair: { type: Boolean, default: false },
})
const entry = defineModel('entry', { type: Object, required: true })

const idPrefix = `tool-${props.tool.id}`
</script>

<template>
  <fieldset class="tool-fields">
    <legend>
      {{ tool.toolTypeName }} <span class="muted">· serial {{ tool.serialNumber }}</span>
    </legend>

    <div class="form-field">
      <label :for="`${idPrefix}-condition`">Condition</label>
      <select :id="`${idPrefix}-condition`" v-model="entry.condition" required>
        <option v-for="condition in TOOL_CONDITIONS" :key="condition" :value="condition">
          {{ condition.charAt(0) + condition.slice(1).toLowerCase() }}
        </option>
      </select>
      <p class="form-hint">Recorded before: {{ tool.condition ?? 'unknown' }}</p>
    </div>

    <div v-if="showRepair" class="form-field checkbox-field">
      <input :id="`${idPrefix}-repair`" v-model="entry.needsRepair" type="checkbox" />
      <label :for="`${idPrefix}-repair`">Needs repair</label>
    </div>

    <div class="form-field">
      <label :for="`${idPrefix}-notes`">
        {{ showRepair && entry.needsRepair ? 'Repair reason (required)' : 'Notes (optional)' }}
      </label>
      <textarea
        :id="`${idPrefix}-notes`"
        v-model="entry.notes"
        rows="2"
        :required="showRepair && entry.needsRepair"
      ></textarea>
    </div>
  </fieldset>
</template>

<style scoped>
.tool-fields {
  margin: 0 0 1rem;
  padding: 1rem 1.25rem 0.25rem;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

.tool-fields legend {
  padding: 0 0.35rem;
  font-weight: 600;
}

.checkbox-field {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.checkbox-field input {
  width: 1.1rem;
  height: 1.1rem;
  accent-color: var(--color-primary);
}

.checkbox-field label {
  margin: 0;
}
</style>

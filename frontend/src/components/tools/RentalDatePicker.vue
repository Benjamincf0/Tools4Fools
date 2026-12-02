<script setup>
import { ref, useId } from 'vue'
import { useRentalDatesStore } from '../../stores/rentalDates'
import { today } from '../../utils/dates'

// Opens a dialog to choose the rental dates shared by all the tools pages.
// text: show a plain "Edit" link instead of the navy button with the dates on it.
defineProps({
  text: { type: Boolean, default: false },
})

const dates = useRentalDatesStore()
const id = useId()

const dialog = ref(null)
const minDate = ref('')
// What is typed in the dialog; only saved to the store when confirmed.
const start = ref('')
const end = ref('')

function open() {
  minDate.value = today()
  start.value = dates.startDate
  end.value = dates.endDate
  dialog.value.showModal()
}

// Moving the start past the end moves the end along with it.
function keepEndAfterStart() {
  if (end.value && end.value < start.value) end.value = start.value
}

function save() {
  dates.setDates(start.value, end.value)
  dialog.value.close()
}

// Lets a page open the dialog from its own button.
defineExpose({ open })
</script>

<template>
  <div class="date-picker">
    <button v-if="text" type="button" class="text-button" @click="open">
      {{ dates.hasDates ? 'Edit' : 'Select' }}<span class="visually-hidden"> rental dates</span>
    </button>
    <button v-else type="button" class="date-button" @click="open">
      <span v-if="dates.hasDates" class="visually-hidden">Change rental dates: </span
      >{{ dates.label || 'Select Dates' }}
    </button>

    <dialog ref="dialog" :aria-labelledby="`${id}-title`">
      <!-- The browser checks the required fields and the earliest dates before save runs. -->
      <form @submit.prevent="save">
        <h2 :id="`${id}-title`">Select Dates</h2>
        <div class="form-field">
          <label :for="`${id}-start`">Start date</label>
          <input
            :id="`${id}-start`"
            v-model="start"
            type="date"
            :min="minDate"
            required
            @change="keepEndAfterStart"
          />
        </div>
        <div class="form-field">
          <label :for="`${id}-end`">End date</label>
          <input :id="`${id}-end`" v-model="end" type="date" :min="start || minDate" required />
          <p class="form-hint">The last day of the rental.</p>
        </div>
        <div class="form-actions">
          <button type="submit" class="button">Save</button>
          <button type="button" class="button button-secondary" @click="dialog.close()">
            Cancel
          </button>
        </div>
      </form>
    </dialog>
  </div>
</template>

<style scoped>
.date-button {
  padding: 0.6rem 1.1rem;
  border: 0;
  border-radius: 4px;
  background: var(--color-primary-hover);
  color: var(--color-on-primary);
  font: inherit;
  font-weight: 600;
  cursor: pointer;
}

.date-button:hover {
  background: var(--color-primary);
}

.text-button {
  padding: 0;
  border: 0;
  background: none;
  color: var(--color-primary);
  font: inherit;
  text-decoration: underline;
  cursor: pointer;
}

dialog {
  width: min(24rem, calc(100vw - 2rem));
  /* base.css removes the margin that centres a dialog. */
  margin: auto;
  padding: 1.5rem;
  border: 1px solid var(--color-border);
  border-radius: 4px;
  background: var(--color-surface);
  color: var(--color-text);
}

dialog::backdrop {
  background: color-mix(in srgb, var(--color-primary-hover) 55%, transparent);
}

h2 {
  margin-bottom: 1rem;
  font-size: 1.25rem;
}
</style>

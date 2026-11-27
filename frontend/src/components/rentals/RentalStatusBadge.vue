<script setup>
import { RENTAL_STATUSES } from '../../services/rentals'

defineProps({
  status: { type: String, required: true },
})
</script>

<template>
  <!-- The text says the status, so the colour is never the only cue. -->
  <span class="status-badge" :class="`status-${status.toLowerCase()}`">
    {{ RENTAL_STATUSES[status] ?? status }}
  </span>
</template>

<style scoped>
.status-badge {
  display: inline-block;
  padding: 0.15rem 0.6rem;
  border-radius: 999px;
  font-size: 0.85rem;
  font-weight: 600;
  white-space: nowrap;
}

.status-awaiting_pickup {
  background: var(--color-warning-background);
  color: var(--color-warning);
}

.status-checked_out {
  background: var(--color-background);
  color: var(--color-primary);
}

.status-returned {
  background: var(--color-success-background);
  color: var(--color-success);
}
</style>

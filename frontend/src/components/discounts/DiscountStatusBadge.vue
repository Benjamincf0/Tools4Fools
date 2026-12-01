<script setup>
import { DISCOUNT_STATUSES } from '../../services/discounts'

defineProps({
  status: { type: String, required: true },
})
</script>

<template>
  <!-- The text says the status, so the colour is never the only cue. -->
  <span class="status-badge" :class="`status-${status.toLowerCase()}`">
    {{ DISCOUNT_STATUSES[status] ?? status }}
  </span>
</template>

<style scoped>
.status-active {
  background: var(--color-success-background);
  color: var(--color-success);
}

.status-scheduled {
  background: var(--color-warning-background);
  color: var(--color-warning);
}

.status-ended {
  background: var(--color-background);
  color: var(--color-text-muted);
}
</style>

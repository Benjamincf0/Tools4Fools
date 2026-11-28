<script setup>
import { TOOL_STATUSES } from '../../services/tools'

defineProps({
  status: { type: String, required: true },
})
</script>

<template>
  <!-- The text says the status, so the colour is never the only cue. -->
  <span class="status-badge" :class="`status-${status.toLowerCase()}`">
    {{ TOOL_STATUSES[status] ?? status }}
  </span>
</template>

<style scoped>
.status-awaiting_inspection {
  background: var(--color-warning-background);
  color: var(--color-warning);
}

.status-under_repair {
  background: var(--color-error-background);
  color: var(--color-error);
}

.status-in_circulation {
  background: var(--color-success-background);
  color: var(--color-success);
}

.status-removed {
  background: var(--color-background);
  color: var(--color-text-muted);
}
</style>

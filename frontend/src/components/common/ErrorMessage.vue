<script setup>
// Shows one or more error messages, e.g. the list the backend sends back.
defineProps({
  messages: { type: Array, default: () => [] },
})
</script>

<template>
  <div v-if="messages.length" class="error-message" role="alert">
    <p v-if="messages.length === 1">{{ messages[0] }}</p>
    <template v-else>
      <p>Please fix the following:</p>
      <ul>
        <li v-for="message in messages" :key="message">{{ message }}</li>
      </ul>
    </template>
  </div>
</template>

<style scoped>
.error-message {
  margin: 1rem 0;
  padding: 0.75rem 1rem;
  border-radius: 6px;
  background: var(--color-error-background);
  color: var(--color-error);
}

.error-message ul {
  margin: 0.35rem 0 0;
  padding-left: 1.25rem;
}
</style>

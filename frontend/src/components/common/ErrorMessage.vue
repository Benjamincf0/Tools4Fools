<script setup>
// Shows one or more error messages, e.g. the list the backend sends back.
defineProps({
  messages: { type: Array, default: () => [] },
})
</script>

<template>
  <div v-if="messages.length" class="message message-error" role="alert">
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
ul {
  margin: 0.35rem 0 0;
  padding-left: 1.25rem;
}
</style>

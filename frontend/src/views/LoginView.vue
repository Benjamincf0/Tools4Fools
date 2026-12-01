<script setup>
import LoginForm from '../components/login/LoginForm.vue'
</script>

<template>
  <main>
    <LoginForm />
  </main>
</template>

<style scoped>
main {
  /* Fills the screen below the header, so the form stays centred. */
  min-height: calc(100vh - 4rem);
  display: grid;
  place-items: center;
  padding: 1.5rem;
  background: var(--color-background);
}
</style>

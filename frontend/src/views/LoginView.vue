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
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 1.5rem;
  background: var(--color-background);
}
</style>

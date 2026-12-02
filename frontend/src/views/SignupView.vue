<script setup>
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiSend, readJson } from '../api'

const username = ref('')
const email = ref('')
const password = ref('')
const busy = ref(false)
const error = ref('')
const created = ref(false)

async function signup() {
  error.value = ''
  busy.value = true
  try {
    await readJson(await apiSend('/accounts', 'POST', {
      username: username.value, email: email.value, password: password.value,
    }))
    created.value = true
    password.value = ''
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <main class="page account-page">
    <section class="card" aria-labelledby="heading">
      <RouterLink to="/">← Home</RouterLink>
      <h1 id="heading">Create an account</h1>
      <template v-if="created">
        <p class="message message-success" role="status">Account created. Please log in to continue.</p>
        <RouterLink to="/login">Go to login</RouterLink>
      </template>
      <form v-else @submit.prevent="signup">
        <label class="form-field">Username<input v-model.trim="username" autocomplete="username" maxlength="100" required /></label>
        <label class="form-field">Email<input v-model.trim="email" type="email" autocomplete="email" maxlength="255" required /></label>
        <label class="form-field">Password<input v-model="password" type="password" autocomplete="new-password" minlength="8" required /></label>
        <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
        <button class="button" type="submit" :disabled="busy">{{ busy ? 'Creating account…' : 'Create account' }}</button>
        <p>Already have an account? <RouterLink to="/login">Log in</RouterLink></p>
      </form>
    </section>
  </main>
</template>

<style scoped>
.account-page { max-width: 40rem; }
h1 { margin: 1rem 0; }
.account-page .card > form { padding: 1.5rem; }
.form-field { display: block; font-weight: 600; }
.form-field input { display: block; margin-top: .35rem; }
form .button { margin-top: .5rem; }
form p { margin: 1.25rem 0 0; }
</style>

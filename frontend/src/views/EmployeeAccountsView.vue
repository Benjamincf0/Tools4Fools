<script setup>
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiSend, readJson } from '../api'

const username = ref('')
const email = ref('')
const password = ref('')
const busy = ref(false)
const error = ref('')
const success = ref('')

async function createEmployee() {
  error.value = ''
  success.value = ''
  busy.value = true
  try {
    const account = await readJson(await apiSend('/accounts/employees', 'POST', {
      username: username.value, email: email.value, password: password.value,
    }))
    success.value = `Employee account ${account.username} created.`
    username.value = ''
    email.value = ''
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
      <h1 id="heading">Create employee account</h1>
      <p>Managers can create an employee account here.</p>
      <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
      <p v-if="success" class="message message-success" role="status">{{ success }}</p>
      <form @submit.prevent="createEmployee">
        <label class="form-field">Username<input v-model.trim="username" autocomplete="off" maxlength="100" required /></label>
        <label class="form-field">Email<input v-model.trim="email" type="email" autocomplete="off" maxlength="255" required /></label>
        <label class="form-field">Initial password<input v-model="password" type="password" autocomplete="new-password" minlength="8" required /></label>
        <p>Use at least 8 characters and no more than 72 UTF-8 bytes.</p>
        <button class="button" type="submit" :disabled="busy">{{ busy ? 'Creating account…' : 'Create employee' }}</button>
      </form>
    </section>
  </main>
</template>

<style scoped>
.account-page { max-width: 40rem; }
h1 { margin: 1rem 0; }
.form-field { display: block; font-weight: 600; }
.form-field input { display: block; margin-top: .35rem; }
form { margin-top: 1rem; }
form p { margin: .75rem 0; }
</style>

<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiFetch, apiSend, readJson } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const account = ref(null)
const username = ref('')
const email = ref('')
const currentPassword = ref('')
const oldPassword = ref('')
const newPassword = ref('')
const loading = ref(true)
const busy = ref(false)
const error = ref('')
const success = ref('')
const signedOut = ref(false)

function showError(e) {
  if (e.status === 401) {
    auth.account = null
    signedOut.value = true
  }
  error.value = e.message
}

onMounted(async () => {
  try {
    account.value = await readJson(await apiFetch('/accounts/me'))
    auth.account = account.value
    username.value = account.value.username
    email.value = account.value.email
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
})

async function saveProfile() {
  error.value = ''
  success.value = ''
  busy.value = true
  const renamed = username.value !== account.value.username
  try {
    const updated = await readJson(await apiSend('/accounts/me', 'PATCH', {
      username: username.value, email: email.value, currentPassword: currentPassword.value,
    }))
    currentPassword.value = ''
    if (renamed) {
      auth.account = null
      signedOut.value = true
      success.value = 'Profile updated. Please log in again with your new username.'
    } else {
      account.value = updated
      auth.account = updated
      success.value = 'Profile updated.'
    }
  } catch (e) {
    showError(e)
  } finally {
    busy.value = false
  }
}

async function changePassword() {
  error.value = ''
  success.value = ''
  busy.value = true
  try {
    await readJson(await apiSend('/accounts/me/password', 'PATCH', {
      currentPassword: oldPassword.value, newPassword: newPassword.value,
    }))
    oldPassword.value = ''
    newPassword.value = ''
    auth.account = null
    signedOut.value = true
    success.value = 'Password changed. Please log in again.'
  } catch (e) {
    showError(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <main class="page account-page">
    <section class="card" aria-labelledby="heading">
      <RouterLink to="/">← Home</RouterLink>
      <h1 id="heading">Your account</h1>
      <p v-if="loading">Loading account…</p>
      <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
      <p v-if="success" class="message message-success" role="status">{{ success }}</p>
      <p v-if="signedOut || (!loading && !account)"><RouterLink to="/login">Log in</RouterLink></p>
      <template v-if="account && !signedOut">
        <form @submit.prevent="saveProfile">
          <h2>Profile</h2>
          <label class="form-field">Username<input v-model.trim="username" autocomplete="username" maxlength="100" required /></label>
          <label class="form-field">Email<input v-model.trim="email" type="email" autocomplete="email" maxlength="255" required /></label>
          <label v-if="username !== account.username" class="form-field">Current password (required to change username)
            <input v-model="currentPassword" type="password" autocomplete="current-password" required />
          </label>
          <button class="button" type="submit" :disabled="busy">Save profile</button>
        </form>
        <form @submit.prevent="changePassword">
          <h2>Change password</h2>
          <label class="form-field">Current password<input v-model="oldPassword" type="password" autocomplete="current-password" required /></label>
          <label class="form-field">New password<input v-model="newPassword" type="password" autocomplete="new-password" minlength="8" required /></label>
          <p>Use at least 8 characters and no more than 72 UTF-8 bytes. You will need to log in again.</p>
          <button class="button" type="submit" :disabled="busy">Change password</button>
        </form>
      </template>
    </section>
  </main>
</template>

<style scoped>
.account-page { max-width: 40rem; }
h1, h2 { margin: 1rem 0; }
.form-field { display: block; font-weight: 600; }
.form-field input { display: block; margin-top: .35rem; }
form { margin-top: 1.5rem; }
form p { margin: .75rem 0; }
</style>

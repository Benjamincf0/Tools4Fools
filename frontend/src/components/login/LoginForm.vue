<script setup>
import { ref } from 'vue'
import { useAuthStore } from '../../stores/auth'

const username = ref('')
const password = ref('')
const auth = useAuthStore()

async function submitLogin() {
  await auth.login(username.value, password.value)
  password.value = ''
}
</script>
<template>
  <section class="login-form" aria-labelledby="login-heading">
    <h1 id="login-heading">{{ auth.account ? 'Your account' : 'Log in' }}</h1>

    <template v-if="auth.account">
      <p role="status">Signed in as {{ auth.account.username }}.</p>
      <button type="button" :disabled="auth.loading" @click="auth.logout()">
        {{ auth.loading ? 'Logging out…' : 'Log out' }}
      </button>
    </template>

    <template v-else>
      <p>Sign in to your hardware store account.</p>

      <form @submit.prevent="submitLogin">
        <label for="login-username">Username</label>
        <input
          id="login-username"
          v-model="username"
          name="username"
          type="text"
          autocomplete="username"
          required
        />

        <label for="login-password">Password</label>
        <input
          id="login-password"
          v-model="password"
          name="password"
          type="password"
          autocomplete="current-password"
          required
        />

        <button type="submit" :disabled="auth.loading">
          {{ auth.loading ? 'Logging in…' : 'Log in' }}
        </button>
      </form>
    </template>

    <p v-if="auth.error" role="alert">{{ auth.error }}</p>
  </section>
</template>

<style scoped>
.login-form {
  width: min(100%, 28rem);
  padding: 2rem;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  background: white;
  color: #1f2937;
}

.login-form p {
  margin: 0.5rem 0 1.5rem;
}

.login-form label {
  display: block;
  margin: 1rem 0 0.35rem;
  font-weight: 600;
}

.login-form input {
  width: 100%;
  padding: 0.7rem;
  border: 1px solid #9ca3af;
  border-radius: 6px;
  font: inherit;
}

.login-form button {
  width: 100%;
  margin-top: 1.5rem;
  padding: 0.75rem;
  border: 0;
  border-radius: 6px;
  background: #174a6e;
  color: white;
  font: inherit;
  cursor: pointer;
}
</style>

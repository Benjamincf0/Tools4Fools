<script setup>
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

const username = ref('')
const password = ref('')
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

async function submitLogin() {
  const loggedIn = await auth.login(username.value, password.value)
  password.value = ''
  // Only follow in-app paths, so a crafted ?redirect= can't send the user to another site.
  const redirect = route.query.redirect
  if (loggedIn && typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')) {
    router.push(redirect)
  }
}
</script>
<template>
  <section class="login-form" aria-labelledby="login-heading">
    <h1 id="login-heading">{{ auth.account ? 'Your account' : 'Log in' }}</h1>

    <template v-if="auth.account">
      <p role="status">Signed in as {{ auth.account.username }}.</p>
      <RouterLink v-if="auth.hasRole('Employee')" class="login-link" :to="{ name: 'employee-rentals' }">
        Go to rentals
      </RouterLink>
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

    <p v-if="auth.error" class="login-error" role="alert">{{ auth.error }}</p>
  </section>
</template>

<style scoped>
.login-form {
  width: min(100%, 28rem);
  padding: 2rem;
  border: 1px solid var(--color-border);
  border-radius: 12px;
  background: var(--color-surface);
  color: var(--color-text);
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
  border: 1px solid var(--color-input-border);
  background: var(--color-surface);
  color: var(--color-text);
  border-radius: 6px;
  font: inherit;
}

.login-form button {
  width: 100%;
  margin-top: 1.5rem;
  padding: 0.75rem;
  border: 0;
  border-radius: 6px;
  background: var(--color-primary);
  color: var(--color-on-primary);
  font: inherit;
  cursor: pointer;
}

.login-form button:hover:not(:disabled) {
  background: var(--color-primary-hover);
}

.login-form button:disabled {
  background: var(--color-disabled-background);
  color: var(--color-disabled-text);
  cursor: not-allowed;
}

.login-form .login-link {
  font-weight: 600;
}

.login-form .login-error {
  margin: 1rem 0 0;
  padding: 0.6rem 0.75rem;
  border-radius: 6px;
  background: var(--color-error-background);
  color: var(--color-error);
}
</style>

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
  if (!loggedIn) return

  // Only follow in-app paths, so a crafted ?redirect= can't send the user to another site.
  const redirect = route.query.redirect
  if (typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')) {
    router.push(redirect)
  } else {
    router.push({ name: 'home' })
  }
}
</script>
<template>
  <section class="card" aria-labelledby="login-heading">
    <RouterLink to="/">← Home</RouterLink>
    <h1 id="login-heading">{{ auth.account ? 'Your account' : 'Log in' }}</h1>

    <template v-if="auth.account">
      <p role="status">Signed in as {{ auth.account.username }}.</p>
      <button type="button" class="button" :disabled="auth.loading" @click="auth.logout()">
        {{ auth.loading ? 'Logging out…' : 'Log out' }}
      </button>
    </template>

    <form v-else @submit.prevent="submitLogin">
      <label class="form-field">
        Username
        <input v-model="username" name="username" type="text" autocomplete="username" required />
      </label>
      <label class="form-field">
        Password
        <input v-model="password" name="password" type="password" autocomplete="current-password" required />
      </label>
      <p v-if="auth.error" class="message message-error" role="alert">{{ auth.error }}</p>
      <button type="submit" class="button" :disabled="auth.loading">
        {{ auth.loading ? 'Logging in…' : 'Log in' }}
      </button>
      <p>Don't have an account? <RouterLink to="/signup">Create an account</RouterLink></p>
    </form>

    <p v-if="auth.account && auth.error" class="message message-error" role="alert">{{ auth.error }}</p>
  </section>
</template>

<style scoped>
/* Same layout as the sign-up page; colours and the form card come from components.css. */
h1 {
  margin: 1rem 0;
}

.card > form {
  padding: 1.5rem;
}

.form-field {
  display: block;
  font-weight: 600;
}

.form-field input {
  display: block;
  margin-top: 0.35rem;
}

form .button {
  margin-top: 0.5rem;
}

form p {
  margin: 1.25rem 0 0;
}
</style>

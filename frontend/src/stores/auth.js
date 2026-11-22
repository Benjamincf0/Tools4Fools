import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', () => {
  const account = ref(null)
  const error = ref('')
  const loading = ref(false)

  // Log in the user with the provided username and password
  async function login(username, password) {
    error.value = ''
    loading.value = true

    try {
      const csrfResponse = await fetch('/auth/csrf', {
        credentials: 'same-origin',
      })

      if (!csrfResponse.ok) {
        throw new Error('Could not get a CSRF token')
      }

      const csrf = await csrfResponse.json()

      const response = await fetch('/auth/login', {
        method: 'POST',
        credentials: 'same-origin',
        headers: {
          'Content-Type': 'application/json',
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ username, password }),
      })

      if (response.status === 401) {
        error.value = 'Invalid username or password.'
        return false
      }

      if (!response.ok) {
        error.value = 'Login failed. Please try again.'
        return false
      }

      account.value = await response.json()
      return true
    } catch {
      error.value = 'Unable to reach the server. Please try again.'
      return false
    } finally {
      loading.value = false
    }
  }

  // Restore the user session if a valid session exists
  async function restoreSession() {
    try {
      const response = await fetch('/accounts/me', {
        credentials: 'same-origin',
      })

      if (!response.ok) {
        account.value = null
        return
      }

      account.value = await response.json()
    } catch {
      account.value = null
    }
  }

  // Log out the user and clear the session
  async function logout() {
    error.value = ''
    loading.value = true

    try {
      const csrfResponse = await fetch('/auth/csrf', {
        credentials: 'same-origin',
      })

      if (!csrfResponse.ok) {
        throw new Error('Could not get a CSRF token')
      }

      const csrf = await csrfResponse.json()

      const response = await fetch('/auth/logout', {
        method: 'POST',
        credentials: 'same-origin',
        headers: {
          [csrf.headerName]: csrf.token,
        },
      })

      if (!response.ok) {
        error.value = 'Could not log out. Please try again.'
        return false
      }

      account.value = null
      return true
    } catch {
      error.value = 'Unable to reach the server. Please try again.'
      return false
    } finally {
      loading.value = false
    }
  }

  return { account, error, loading, login, restoreSession, logout }
})

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { apiGet } from '../api'
import { categorySlug } from '../services/tools'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const error = ref('')

onMounted(async () => {
  const role = route.params.role
  if (!import.meta.env.VITE_DEMO_RUN_ID || !['localhost', 'localhost.', '127.0.0.1'].includes(window.location.hostname) || !['manager', 'employee', 'customer'].includes(role)) {
    error.value = 'This demo link is only available in a local demo.'
    return
  }
  const loggedIn = await auth.login(`demo_${role}`, 'DemoPass321!')
  if (!loggedIn) {
    error.value = auth.error || 'Unable to sign in to the demo.'
    return
  }
  if (role === 'manager') {
    await router.replace({ name: 'manager-discounts' })
    return
  }
  if (role === 'employee') {
    await router.replace({ name: 'employee-rentals' })
    return
  }
  try {
    const tool = (await apiGet('/tool-types')).find((item) => item.name === 'Cordless drill')
    if (!tool) throw new Error('The demo tool was not found. Restart the demo setup.')
    await router.replace({ name: 'tool-type', params: { category: categorySlug(tool.category), id: tool.id }, hash: '#reviews-heading' })
  } catch (e) {
    error.value = e.message
  }
})
</script>

<template>
  <main class="page">
    <p v-if="error" class="message message-error" role="alert">{{ error }}</p>
    <p v-else role="status">Opening your demo…</p>
  </main>
</template>

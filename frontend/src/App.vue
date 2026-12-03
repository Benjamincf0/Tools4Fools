<script setup>
import { onMounted } from 'vue'
import { RouterView } from 'vue-router'
import AppHeader from './components/layout/AppHeader.vue'
import { useAuthStore } from './stores/auth'

const auth = useAuthStore()

onMounted(() => {
  if (import.meta.env.VITE_DEMO_RUN_ID) {
    const titles = { '127.0.0.1': 'Manager — Discounts', 'localhost': 'Customer — Reviews', 'localhost.': 'Employee — Rentals' }
    document.title = titles[window.location.hostname] || 'Hardware Store'
  }
  // Demo entry signs in explicitly; avoid a concurrent stale session restoration.
  if (!(import.meta.env.VITE_DEMO_RUN_ID && window.location.pathname.startsWith('/__demo/'))) auth.restoreSession()
})
</script>

<template>
  <AppHeader />
  <RouterView />
</template>

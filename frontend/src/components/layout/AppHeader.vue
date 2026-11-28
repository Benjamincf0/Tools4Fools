<script setup>
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const router = useRouter()

// Links shown to each role. Pages for other roles can add their own entries here.
const ROLE_LINKS = [
  { role: 'Employee', label: 'Rentals', to: { name: 'employee-rentals' } },
  { role: 'Employee', label: 'Tool inspection', to: { name: 'employee-tools' } },
  { role: 'Manager', label: 'Inventory', to: { name: 'manager-inventory' } },
  { role: 'Manager', label: 'Discounts', to: { name: 'manager-discounts' } },
  { role: 'Customer', label: 'Rewards', to: { name: 'customer-rewards' } },
]

async function logOut() {
  if (await auth.logout()) router.push({ name: 'login' })
}
</script>

<template>
  <header class="app-header">
    <RouterLink class="brand" :to="{ name: 'home' }">Hardware Store</RouterLink>

    <nav aria-label="Main">
      <ul>
        <li><RouterLink class="nav-link" :to="{ name: 'workshops' }">Workshops</RouterLink></li>
        <template v-for="link in ROLE_LINKS" :key="link.label">
          <li v-if="auth.hasRole(link.role)">
            <RouterLink class="nav-link" :to="link.to">{{ link.label }}</RouterLink>
          </li>
        </template>
      </ul>
    </nav>

    <div class="account">
      <template v-if="auth.account">
        <span class="muted">Signed in as {{ auth.account.username }}</span>
        <button type="button" class="button button-secondary button-small" :disabled="auth.loading" @click="logOut">
          {{ auth.loading ? 'Logging out…' : 'Log out' }}
        </button>
      </template>
      <RouterLink v-else class="button button-small" :to="{ name: 'login' }">Log in</RouterLink>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem 1.5rem;
  padding: 0.75rem 1.5rem;
  border-bottom: 1px solid var(--color-border);
  background: var(--color-surface);
}

.brand {
  color: var(--color-heading);
  font-size: 1.1rem;
  font-weight: 700;
  text-decoration: none;
}

nav {
  flex: 1;
}

nav ul {
  display: flex;
  flex-wrap: wrap;
  gap: 0.25rem;
  margin: 0;
  padding: 0;
  list-style: none;
}

.nav-link {
  display: block;
  padding: 0.4rem 0.75rem;
  border-radius: 6px;
  color: var(--color-text);
  font-weight: 600;
  text-decoration: none;
}

.nav-link:hover {
  background: var(--color-background);
}

/* RouterLink adds this class on the current section, including its subpages. */
.nav-link.router-link-active {
  background: var(--color-background);
  color: var(--color-primary);
}

.account {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
}
</style>

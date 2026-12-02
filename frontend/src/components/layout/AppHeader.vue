<script setup>
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { useCartStore } from '../../stores/cart'

const auth = useAuthStore()
const cart = useCartStore()
const router = useRouter()

// Links shown to each role. Pages for other roles can add their own entries here.
const ROLE_LINKS = [
  { role: 'Employee', label: 'Rentals', to: { name: 'employee-rentals' } },
  { role: 'Employee', label: 'Tool inspection', to: { name: 'employee-tools' } },
  { role: 'Manager', label: 'Employees', to: { name: 'manager-create-employee' } },
  { role: 'Manager', label: 'Inventory', to: { name: 'manager-inventory' } },
  { role: 'Manager', label: 'Discounts', to: { name: 'manager-discounts' } },
  { role: 'Manager', label: 'Manage workshops', to: { name: 'manager-workshops' } },
  { role: 'Customer', label: 'Rewards', to: { name: 'customer-rewards' } },
]

async function logOut() {
  if (await auth.logout()) router.push({ name: 'login' })
}
</script>

<template>
  <header class="app-header">
    <RouterLink class="brand" :to="{ name: 'home' }" aria-label="Tools4Fools home">
      <img src="../../assets/tools4fools-logo.png" alt="Tools4Fools" />
    </RouterLink>

    <nav aria-label="Main">
      <ul>
        <li><RouterLink class="nav-link" :to="{ name: 'tools' }">Tools</RouterLink></li>
        <li><RouterLink class="nav-link" :to="{ name: 'workshops' }">Workshops</RouterLink></li>
        <template v-for="link in ROLE_LINKS" :key="link.label">
          <li v-if="auth.hasRole(link.role)">
            <RouterLink class="nav-link" :to="link.to">{{ link.label }}</RouterLink>
          </li>
        </template>
        <li v-if="cart.canUse">
          <RouterLink class="nav-link" :to="{ name: 'cart' }">
            Cart ({{ cart.totalQuantity }})
          </RouterLink>
        </li>
      </ul>
    </nav>

    <div class="account">
      <template v-if="auth.account">
        <span class="muted">Signed in as {{ auth.account.username }}</span>
        <RouterLink class="button button-secondary button-small" :to="{ name: 'account' }"
          >Profile</RouterLink
        >
        <button
          type="button"
          class="button button-secondary button-small"
          :disabled="auth.loading"
          @click="logOut"
        >
          {{ auth.loading ? 'Logging out…' : 'Log out' }}
        </button>
      </template>
      <template v-else>
        <RouterLink class="button button-small" :to="{ name: 'login' }">Log in</RouterLink>
        <RouterLink class="button button-small account-signup" :to="{ name: 'signup' }"
          >Sign up</RouterLink
        >
      </template>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem 1.75rem;
  padding: 0.9rem clamp(1rem, 3vw, 2.5rem);
  border-bottom: 4px solid var(--color-primary);
  background-color: var(--color-primary-hover);
  background-image:
    linear-gradient(
      color-mix(in srgb, var(--color-on-primary) 7%, transparent) 1px,
      transparent 1px
    ),
    linear-gradient(
      90deg,
      color-mix(in srgb, var(--color-on-primary) 7%, transparent) 1px,
      transparent 1px
    );
  background-size: 28px 28px;
}

.brand {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
}

.brand img {
  display: block;
  width: clamp(9rem, 18vw, 12rem);
  height: auto;
  filter: grayscale(1) contrast(5);
  mix-blend-mode: screen;
}

nav {
  flex: 1;
}

nav ul {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin: 0;
  padding: 0;
  list-style: none;
}

.nav-link {
  position: relative;
  display: block;
  padding: 0.6rem 1rem;
  border: 1px solid color-mix(in srgb, var(--color-on-primary) 55%, transparent);
  border-radius: 0.2rem;
  background: color-mix(in srgb, var(--color-on-primary) 8%, transparent);
  color: var(--color-on-primary);
  font-size: 0.85rem;
  font-weight: 600;
  letter-spacing: 0.07em;
  text-decoration: none;
  text-transform: uppercase;
}

.nav-link::after {
  position: absolute;
  top: -1px;
  right: -1px;
  width: 0.55rem;
  height: 0.55rem;
  background: var(--color-primary-hover);
  clip-path: polygon(0 0, 100% 0, 100% 100%);
  content: '';
}

.nav-link:hover {
  background: color-mix(in srgb, var(--color-on-primary) 18%, transparent);
}

/* RouterLink adds this class on the current section, including its subpages. */
.nav-link.router-link-active {
  background: var(--color-surface);
  color: var(--color-primary);
  box-shadow: inset 0 -3px 0 var(--color-primary);
}

.account {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
}

.account .muted {
  color: var(--color-on-primary);
  font-size: 0.9rem;
}

.account .button {
  border-color: var(--color-on-primary);
  background: transparent;
  color: var(--color-on-primary);
}

.account .button:hover:not(:disabled) {
  background: var(--color-surface);
  color: var(--color-primary);
}

.account .account-signup {
  background: var(--color-surface);
  color: var(--color-primary);
}

.brand:focus-visible,
.nav-link:not(.router-link-active):focus-visible {
  outline-color: var(--color-on-primary);
}
</style>

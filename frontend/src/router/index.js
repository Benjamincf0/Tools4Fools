import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
    },
    {
      path: '/about',
      name: 'about',
      component: () => import('../views/AboutView.vue'),
    },
    {
      path: '/manager/inventory',
      name: 'manager-inventory',
      component: () => import('../views/ManagerInventoryView.vue'),
      // If a user isn't logged in or isn't manager, we wanna redirect to login.
      // We use the meta json to detect it.
      meta: { role: 'Manager' },
    },
    {
      path: '/manager/workshops',
      name: 'manager-workshops',
      component: () => import('../views/ManagerWorkshopsView.vue'),
      meta: { role: 'Manager' },
    },
  ],
})

// Routes with meta.role require a logged-in account with that role; others go to the login page.
router.beforeEach(async (to) => {
  if (!to.meta.role) {
    // If the route has no meta.role, we let it route to the specified Vue component.
    return true
  }

  const auth = useAuthStore()

  // On a page refresh the session may not be restored yet.
  if (!auth.account) {
    await auth.restoreSession()
  }

  // Check that the user account's role matches the required role for this route.
  if (!auth.account?.roles?.includes(to.meta.role)) {
    return { name: 'login' }
  }

  return true
})

export default router

import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { useAuthStore } from '../stores/auth'

const employeeOnly = { requiresRole: 'Employee' }
const managerOnly = { requiresRole: 'Manager' }
const customerOnly = { requiresRole: 'Customer' }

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
      path: '/account',
      name: 'account',
      component: () => import('../views/ProfileView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/signup',
      name: 'signup',
      component: () => import('../views/SignupView.vue'),
    },
    {
      path: '/workshops',
      name: 'workshops',
      component: () => import('../views/WorkshopsView.vue'),
    },
    {
      // Nested under /tools so the Tools link in the header stays highlighted on every tools page.
      // category is the lowercase ToolCategory, e.g. /tools/power_tools/3.
      path: '/tools',
      children: [
        {
          path: '',
          name: 'tools',
          component: () => import('../views/tools/ToolCategoriesView.vue'),
        },
        {
          path: ':category',
          name: 'tool-category',
          component: () => import('../views/tools/ToolCategoryView.vue'),
        },
        {
          path: ':category/:id',
          name: 'tool-type',
          component: () => import('../views/tools/ToolTypeView.vue'),
        },
      ],
    },
    {
      path: '/cart',
      name: 'cart',
      component: () => import('../views/CartView.vue'),
      meta: { requiresRole: ['Customer', 'Employee'] },
    },
    {
      path: '/about',
      name: 'about',
      component: () => import('../views/AboutView.vue'),
    },
    {
      path: '/employee/rentals',
      name: 'employee-rentals',
      component: () => import('../views/employee/RentalsView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/employee/rentals/:id',
      name: 'employee-rental-details',
      component: () => import('../views/employee/RentalDetailsView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/employee/rentals/:id/checkout',
      name: 'employee-rental-checkout',
      component: () => import('../views/employee/RentalCheckoutView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/employee/rentals/:id/return',
      name: 'employee-rental-return',
      component: () => import('../views/employee/RentalReturnView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/employee/tools',
      name: 'employee-tools',
      component: () => import('../views/employee/ToolInspectionView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/employee/tools/:id/verify',
      name: 'employee-tool-verify',
      component: () => import('../views/employee/ToolVerifyView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/employee/tools/:id/history',
      name: 'employee-tool-history',
      component: () => import('../views/employee/ToolHistoryView.vue'),
      meta: employeeOnly,
    },
    {
      path: '/manager/employees/new',
      name: 'manager-create-employee',
      component: () => import('../views/EmployeeAccountsView.vue'),
      meta: managerOnly,
    },
    {
      path: '/manager/inventory',
      name: 'manager-inventory',
      component: () => import('../views/ManagerInventoryView.vue'),
      meta: managerOnly,
    },
    {
      path: '/manager/discounts',
      name: 'manager-discounts',
      component: () => import('../views/manager/DiscountsView.vue'),
      meta: managerOnly,
    },
    {
      path: '/manager/discounts/new',
      name: 'manager-discount-new',
      component: () => import('../views/manager/DiscountFormView.vue'),
      meta: managerOnly,
    },
    {
      path: '/manager/discounts/:id/edit',
      name: 'manager-discount-edit',
      component: () => import('../views/manager/DiscountFormView.vue'),
      meta: managerOnly,
    },
    {
      path: '/customer/rewards',
      name: 'customer-rewards',
      component: () => import('../views/customer/RewardsView.vue'),
      meta: customerOnly,
    },
    {
      path: '/manager/workshops',
      name: 'manager-workshops',
      component: () => import('../views/ManagerWorkshopsView.vue'),
      meta: managerOnly,
    },
    {
      path: '/manager/workshops/new',
      name: 'manager-workshop-new',
      component: () => import('../views/ManagerWorkshopFormView.vue'),
      meta: managerOnly,
    },
    {
      path: '/manager/workshops/:id/edit',
      name: 'manager-workshop-edit',
      component: () => import('../views/ManagerWorkshopFormView.vue'),
      meta: managerOnly,
    },
  ],
})

// These entry links exist only in the isolated demo build.
if (import.meta.env.VITE_DEMO_RUN_ID) {
  router.addRoute({ path: '/__demo/:role', name: 'demo-entry', component: () => import('../views/DemoEntryView.vue') })
}

// Pages with meta.requiresRole need a logged-in account with that role, or any role in a list. On a page reload the
// store is empty, so the session is restored first; without one, the user is sent to log in
// and brought back afterwards.
router.beforeEach(async (to) => {
  const role = to.meta.requiresRole
  if (!role && !to.meta.requiresAuth) return true

  const auth = useAuthStore()
  if (!auth.account) await auth.restoreSession()
  if (!auth.account) return { name: 'login', query: { redirect: to.fullPath } }
  return !role || [role].flat().some(auth.hasRole) ? true : { name: 'home' }
})

export default router

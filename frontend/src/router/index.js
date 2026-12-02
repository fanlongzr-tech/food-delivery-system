import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

// M0 keeps route components statically imported so the dev-server dependency graph is complete on
// startup. M2 enables route-level code splitting.
import UserLayout from '@/layouts/UserLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'
import UserLogin from '@/views/user/Login.vue'
import Home from '@/views/user/Home.vue'
import Cart from '@/views/user/Cart.vue'
import Checkout from '@/views/user/Checkout.vue'
import Orders from '@/views/user/Orders.vue'
import OrderDetail from '@/views/user/OrderDetail.vue'
import Me from '@/views/user/Me.vue'
import AdminLogin from '@/views/admin/Login.vue'
import AdminDashboard from '@/views/admin/Dashboard.vue'
import AdminOrders from '@/views/admin/Orders.vue'

const routes = [
  {
    path: '/login',
    name: 'user-login',
    component: UserLogin,
    meta: { public: true }
  },
  {
    path: '/',
    component: UserLayout,
    children: [
      { path: '', name: 'home', component: Home },
      { path: 'cart', name: 'cart', component: Cart },
      { path: 'checkout', name: 'checkout', component: Checkout },
      { path: 'orders', name: 'orders', component: Orders },
      { path: 'orders/:id', name: 'order-detail', component: OrderDetail },
      { path: 'me', name: 'me', component: Me }
    ]
  },
  {
    path: '/admin/login',
    name: 'admin-login',
    component: AdminLogin,
    meta: { public: true }
  },
  {
    path: '/admin',
    component: AdminLayout,
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'admin-dashboard', component: AdminDashboard },
      { path: 'orders', name: 'admin-orders', component: AdminOrders }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    return savedPosition || { top: 0 }
  }
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (to.path === '/login' && auth.isUser) {
      return { path: '/' }
    }
    if (to.path === '/admin/login' && auth.isAdmin) {
      return { path: '/admin/dashboard' }
    }
    return true
  }
  if (to.path.startsWith('/admin')) {
    if (!auth.isAdmin) {
      return { path: '/admin/login', query: { redirect: to.fullPath } }
    }
    return true
  }
  if (!auth.isUser) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router

import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

// Layouts stay eager so the shell paints immediately; every page is a separate chunk (M2, §10.2).
import UserLayout from '@/layouts/UserLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

const UserLogin = () => import('@/views/user/Login.vue')
const Home = () => import('@/views/user/Home.vue')
const Cart = () => import('@/views/user/Cart.vue')
const Checkout = () => import('@/views/user/Checkout.vue')
const Orders = () => import('@/views/user/Orders.vue')
const OrderDetail = () => import('@/views/user/OrderDetail.vue')
const Me = () => import('@/views/user/Me.vue')
const Address = () => import('@/views/user/Address.vue')
const AdminLogin = () => import('@/views/admin/Login.vue')
const AdminDashboard = () => import('@/views/admin/Dashboard.vue')
const AdminOrders = () => import('@/views/admin/Orders.vue')
const AdminCategories = () => import('@/views/admin/Categories.vue')
const AdminDishes = () => import('@/views/admin/Dishes.vue')
const AdminSetmeals = () => import('@/views/admin/Setmeals.vue')
const AdminEmployees = () => import('@/views/admin/Employees.vue')
const AdminUsers = () => import('@/views/admin/Users.vue')
const AdminSales = () => import('@/views/admin/Sales.vue')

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
      { path: 'address', name: 'address', component: Address },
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
      { path: 'orders', name: 'admin-orders', component: AdminOrders },
      { path: 'categories', name: 'admin-categories', component: AdminCategories },
      { path: 'dishes', name: 'admin-dishes', component: AdminDishes },
      { path: 'setmeals', name: 'admin-setmeals', component: AdminSetmeals },
      { path: 'employees', name: 'admin-employees', component: AdminEmployees },
      { path: 'users', name: 'admin-users', component: AdminUsers },
      { path: 'sales', name: 'admin-sales', component: AdminSales }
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

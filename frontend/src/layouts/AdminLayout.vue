<template>
  <div class="admin-shell">
    <aside class="admin-sidebar">
      <div class="admin-brand">
        <span class="brand-mark">KB</span>
        <div>
          Kowloon Bites
          <small>Merchant console</small>
        </div>
      </div>
      <nav class="admin-nav">
        <router-link to="/admin/dashboard" class="admin-nav-link" :class="{ active: route.name === 'admin-dashboard' }">
          Overview
        </router-link>
        <router-link to="/admin/orders" class="admin-nav-link" :class="{ active: route.name === 'admin-orders' }">
          Order board
        </router-link>
        <router-link to="/admin/sales" class="admin-nav-link" :class="{ active: route.name === 'admin-sales' }">
          Sales
        </router-link>
        <router-link to="/admin/categories" class="admin-nav-link" :class="{ active: route.name === 'admin-categories' }">
          Categories
        </router-link>
        <router-link to="/admin/dishes" class="admin-nav-link" :class="{ active: route.name === 'admin-dishes' }">
          Dishes
        </router-link>
        <router-link to="/admin/setmeals" class="admin-nav-link" :class="{ active: route.name === 'admin-setmeals' }">
          Setmeals
        </router-link>
        <router-link to="/admin/employees" class="admin-nav-link" :class="{ active: route.name === 'admin-employees' }">
          Employees
        </router-link>
        <router-link to="/admin/users" class="admin-nav-link" :class="{ active: route.name === 'admin-users' }">
          Customers
        </router-link>
      </nav>
      <div class="admin-sidebar-foot">
        Signed in as {{ auth.displayName }}
        <button type="button" @click="signOut">Sign out</button>
      </div>
    </aside>

    <main class="admin-main">
      <header class="admin-topbar">
        <h1>{{ title }}</h1>
        <span class="spacer"></span>
        <span class="admin-user">{{ auth.displayName }}</span>
      </header>
      <div class="admin-content">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const title = computed(() => {
  const titles = {
    'admin-dashboard': 'Overview',
    'admin-orders': 'Order board',
    'admin-sales': 'Sales & query plans',
    'admin-categories': 'Categories',
    'admin-dishes': 'Dishes',
    'admin-setmeals': 'Setmeals',
    'admin-employees': 'Employees',
    'admin-users': 'Customers'
  }
  return titles[route.name] || 'Merchant console'
})

function signOut() {
  auth.logout()
  router.push('/admin/login')
}
</script>

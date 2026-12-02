<template>
  <aside class="admin-sidebar" :class="{ collapsed, embedded }">
    <div class="admin-brand" :title="collapsed ? 'Kowloon Bites' : ''">
      <span class="brand-mark">KB</span>
      <div v-if="!collapsed" class="admin-brand-text">
        Kowloon Bites
        <small>Merchant console</small>
      </div>
    </div>

    <nav class="admin-nav" aria-label="Merchant sections">
      <router-link
        v-for="link in links"
        :key="link.name"
        :to="link.to"
        class="admin-nav-link"
        :class="{ active: route.name === link.name }"
        :title="collapsed ? link.label : ''"
        @click="$emit('navigate')"
      >
        <span class="nav-glyph" aria-hidden="true">{{ link.glyph }}</span>
        <span v-if="!collapsed" class="nav-label">{{ link.label }}</span>
      </router-link>
    </nav>

    <div class="admin-sidebar-foot">
      <span v-if="!collapsed" class="admin-foot-user">Signed in as {{ auth.displayName }}</span>
      <button type="button" :title="`Sign out ${auth.displayName}`" @click="signOut">
        {{ collapsed ? 'Out' : 'Sign out' }}
      </button>
    </div>
  </aside>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

defineProps({
  collapsed: { type: Boolean, default: false },
  embedded: { type: Boolean, default: false }
})

defineEmits(['navigate'])

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const links = [
  { name: 'admin-dashboard', to: '/admin/dashboard', label: 'Overview', glyph: 'O' },
  { name: 'admin-orders', to: '/admin/orders', label: 'Order board', glyph: 'B' },
  { name: 'admin-sales', to: '/admin/sales', label: 'Sales', glyph: 'S' },
  { name: 'admin-categories', to: '/admin/categories', label: 'Categories', glyph: 'C' },
  { name: 'admin-dishes', to: '/admin/dishes', label: 'Dishes', glyph: 'D' },
  { name: 'admin-setmeals', to: '/admin/setmeals', label: 'Setmeals', glyph: 'M' },
  { name: 'admin-employees', to: '/admin/employees', label: 'Employees', glyph: 'E' },
  { name: 'admin-users', to: '/admin/users', label: 'Customers', glyph: 'U' }
]

function signOut() {
  auth.logout()
  router.push('/admin/login')
}
</script>

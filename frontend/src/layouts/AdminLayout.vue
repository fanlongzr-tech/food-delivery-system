<template>
  <div class="console">
    <aside class="console__rail" :class="{ 'is-open': railOpen }" aria-label="Merchant sections">
      <router-link to="/admin/dashboard" class="console__brand" @click="railOpen = false">
        <span class="brand-seal" aria-hidden="true">九</span>
        <span class="console__brand-text">
          Kowloon Bites
          <small>Merchant console</small>
        </span>
      </router-link>

      <nav class="console-nav">
        <router-link
          v-for="(link, index) in links"
          :key="link.name"
          :to="link.to"
          :class="{ 'is-active': route.name === link.name }"
          @click="railOpen = false"
        >
          <span class="console-nav__index">{{ String(index + 1).padStart(2, '0') }}</span>
          <span>{{ link.label }}</span>
        </router-link>
      </nav>

      <div class="console__rail-foot">
        <div>
          Signed in as
          <strong>{{ auth.displayName }}</strong>
        </div>
        <button type="button" @click="signOut">Sign out</button>
      </div>
    </aside>

    <div v-if="railOpen" class="rail-scrim" @click="railOpen = false"></div>

    <div class="console__main">
      <header class="console__topbar">
        <button
          type="button"
          class="icon-btn console__burger"
          aria-label="Open navigation"
          @click="railOpen = true"
        >
          <svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true">
            <path d="M3 6h14M3 10h14M3 14h14" stroke="currentColor" stroke-width="1.4" />
          </svg>
        </button>
        <p class="console__crumb">
          <span>Console</span>
          <span class="console__crumb-sep" aria-hidden="true">/</span>
          <span class="console__crumb-here">{{ title }}</span>
        </p>
        <p class="eyebrow eyebrow--plain">{{ subtitle }}</p>
      </header>

      <div class="console__content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const railOpen = ref(false)

const links = [
  { name: 'admin-dashboard', to: '/admin/dashboard', label: 'Overview' },
  { name: 'admin-orders', to: '/admin/orders', label: 'Order board' },
  { name: 'admin-sales', to: '/admin/sales', label: 'Sales & plans' },
  { name: 'admin-categories', to: '/admin/categories', label: 'Categories' },
  { name: 'admin-dishes', to: '/admin/dishes', label: 'Dishes' },
  { name: 'admin-setmeals', to: '/admin/setmeals', label: 'Combos' },
  { name: 'admin-employees', to: '/admin/employees', label: 'Employees' },
  { name: 'admin-users', to: '/admin/users', label: 'Customers' }
]

const meta = {
  'admin-dashboard': ['Overview', 'Live snapshot'],
  'admin-orders': ['Order board', 'Kitchen queue'],
  'admin-sales': ['Sales & plans', 'Analytics'],
  'admin-categories': ['Categories', 'Menu structure'],
  'admin-dishes': ['Dishes', 'Menu'],
  'admin-setmeals': ['Combos', 'Menu'],
  'admin-employees': ['Employees', 'Team'],
  'admin-users': ['Customers', 'Support']
}

const title = computed(() => meta[route.name]?.[0] || 'Merchant console')
const subtitle = computed(() => meta[route.name]?.[1] || 'Kowloon Bites')

watch(
  () => route.fullPath,
  () => {
    railOpen.value = false
  }
)

function signOut() {
  auth.logout()
  router.push('/admin/login')
}
</script>

<style scoped>
.rail-scrim {
  position: fixed;
  inset: 0;
  z-index: 65;
  background: rgba(23, 19, 14, 0.4);
}

@media (min-width: 901px) {
  .rail-scrim {
    display: none;
  }
}
</style>

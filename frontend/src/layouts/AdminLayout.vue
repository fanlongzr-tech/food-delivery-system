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

const title = computed(() => (route.name === 'admin-orders' ? 'Order board' : 'Overview'))

function signOut() {
  auth.logout()
  router.push('/admin/login')
}
</script>

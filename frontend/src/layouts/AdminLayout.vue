<template>
  <div class="admin-shell">
    <AdminSidebarNav
      v-if="!isMobile"
      :collapsed="sidebarCollapsed"
      @navigate="drawerOpen = false"
    />

    <el-drawer
      v-if="isMobile"
      v-model="drawerOpen"
      direction="ltr"
      size="260px"
      :with-header="false"
      class="admin-nav-drawer"
      append-to-body
    >
      <AdminSidebarNav embedded @navigate="drawerOpen = false" />
    </el-drawer>

    <main class="admin-main">
      <header class="admin-topbar">
        <button
          v-if="isMobile"
          class="admin-menu-button"
          type="button"
          aria-label="Open navigation"
          @click="drawerOpen = true"
        >
          <svg
            viewBox="0 0 24 24"
            width="19"
            height="19"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
          >
            <path d="M4 7h16M4 12h16M4 17h16" />
          </svg>
        </button>
        <button
          v-else-if="isDesktop"
          class="admin-menu-button"
          type="button"
          :aria-label="collapsed ? 'Expand sidebar' : 'Collapse sidebar'"
          @click="collapsed = !collapsed"
        >
          <svg
            viewBox="0 0 24 24"
            width="19"
            height="19"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
          >
            <path v-if="collapsed" d="M9 6l6 6-6 6" />
            <path v-else d="M15 6l-6 6 6 6" />
          </svg>
        </button>
        <h1>{{ title }}</h1>
        <span class="spacer"></span>
        <span class="admin-user">{{ auth.displayName }}</span>
      </header>

      <div v-if="isMobile" class="admin-mobile-banner">
        Best viewed on a tablet or desktop. Pull the menu open with ☰.
      </div>

      <div class="admin-content">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import AdminSidebarNav from '@/layouts/AdminSidebarNav.vue'
import { useAuthStore } from '@/stores/auth'
import { useViewport } from '@/composables/useViewport'

const route = useRoute()
const auth = useAuthStore()
const { isMobile, isTablet, isDesktop } = useViewport()

const drawerOpen = ref(false)
const collapsed = ref(false)
// md is always the 64px icon rail; lg/xl can toggle it manually.
const sidebarCollapsed = computed(() => isTablet.value || collapsed.value)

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
</script>

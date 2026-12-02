<template>
  <div class="user-shell">
    <header class="user-header">
      <div class="user-header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">KB</span>
          <span class="brand-name">Kowloon Bites</span>
        </router-link>
        <nav class="user-nav">
          <router-link to="/" class="nav-link" :class="{ active: isMenu }">Menu</router-link>
          <router-link to="/orders" class="nav-link" :class="{ active: isOrders }"
            >My orders</router-link
          >
          <router-link to="/me" class="nav-link" :class="{ active: isMe }">Account</router-link>
        </nav>
        <div class="user-actions">
          <router-link v-if="isMobile" to="/cart" class="icon-button">
            Cart
            <span v-if="cart.totalNumber" class="cart-badge">{{ cart.totalNumber }}</span>
          </router-link>
          <button v-else class="icon-button" type="button" @click="cartOpen = true">
            Cart
            <span v-if="cart.totalNumber" class="cart-badge">{{ cart.totalNumber }}</span>
          </button>
          <button class="icon-button signout" type="button" @click="signOut">Sign out</button>
        </div>
      </div>
    </header>

    <main class="user-main">
      <router-view />
    </main>

    <footer class="user-footer">
      DSC5003 Track 1 · Menu, prices and stock are served by the backend.
    </footer>

    <nav class="bottom-tabs">
      <router-link to="/" class="bottom-tab" :class="{ active: isMenu }">
        <span class="tab-dot"></span>
        <span>Menu</span>
      </router-link>
      <router-link to="/cart" class="bottom-tab" :class="{ active: route.path === '/cart' }">
        <span class="tab-dot"></span>
        <span>Cart{{ cart.totalNumber ? ` (${cart.totalNumber})` : '' }}</span>
      </router-link>
      <router-link to="/orders" class="bottom-tab" :class="{ active: isOrders }">
        <span class="tab-dot"></span>
        <span>Orders</span>
      </router-link>
      <router-link to="/me" class="bottom-tab" :class="{ active: isMe }">
        <span class="tab-dot"></span>
        <span>Account</span>
      </router-link>
    </nav>

    <el-drawer
      v-model="cartOpen"
      title="Your cart"
      :size="drawerSize"
      class="cart-drawer"
      append-to-body
    >
      <CartPanel @navigate="cartOpen = false" />
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CartPanel from '@/components/CartPanel.vue'
import { getCart } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { useViewport } from '@/composables/useViewport'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()
const { isMobile } = useViewport()

const cartOpen = ref(false)
const drawerSize = computed(() => (isMobile.value ? '92%' : '380px'))

const isMenu = computed(() => route.path === '/')
const isOrders = computed(() => route.path.startsWith('/orders'))
const isMe = computed(() => route.path === '/me')

onMounted(async () => {
  if (!auth.isUser) return
  try {
    cart.setCart(await getCart())
  } catch {
    // The global response interceptor already surfaced the error.
  }
})

function signOut() {
  auth.logout()
  cart.clear()
  router.push('/login')
}
</script>

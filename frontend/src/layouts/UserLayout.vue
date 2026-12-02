<template>
  <div class="user-shell" :class="{ 'has-float-cart': showFloatCart }">
    <header class="user-header">
      <div class="user-header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">KB</span>
          <span class="brand-text">
            <span class="brand-name">Kowloon Bites</span>
            <span class="brand-sub">Hong Kong · 30 min delivery</span>
          </span>
        </router-link>

        <nav class="user-nav">
          <router-link to="/" class="nav-link" :class="{ active: isMenu }">Menu</router-link>
          <router-link to="/orders" class="nav-link" :class="{ active: isOrders }">
            My orders
          </router-link>
          <router-link to="/me" class="nav-link" :class="{ active: isMe }">Account</router-link>
        </nav>

        <div class="user-actions">
          <router-link v-if="isMobile" to="/cart" class="header-chip">
            <svg
              viewBox="0 0 24 24"
              width="16"
              height="16"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <circle cx="9" cy="20" r="1.4" />
              <circle cx="18" cy="20" r="1.4" />
              <path d="M3 4h2l2.2 11.2a1.6 1.6 0 0 0 1.6 1.3h8.6a1.6 1.6 0 0 0 1.6-1.3L21 8H6" />
            </svg>
            Cart
            <span v-if="cart.totalNumber" class="cart-badge">{{ cart.totalNumber }}</span>
          </router-link>
          <button v-else class="header-chip" type="button" @click="cartOpen = true">
            <svg
              viewBox="0 0 24 24"
              width="16"
              height="16"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <circle cx="9" cy="20" r="1.4" />
              <circle cx="18" cy="20" r="1.4" />
              <path d="M3 4h2l2.2 11.2a1.6 1.6 0 0 0 1.6 1.3h8.6a1.6 1.6 0 0 0 1.6-1.3L21 8H6" />
            </svg>
            Cart
            <span v-if="cart.totalNumber" class="cart-badge">{{ cart.totalNumber }}</span>
          </button>
          <button class="header-chip signout" type="button" @click="signOut">Sign out</button>
        </div>
      </div>
    </header>

    <main class="user-main">
      <router-view />
    </main>

    <footer class="user-footer">
      DSC5003 Track 1 · Prices, stock and order state are decided by the backend.
    </footer>

    <nav class="bottom-tabs">
      <router-link to="/" class="bottom-tab" :class="{ active: isMenu }">
        <svg
          class="tab-icon"
          viewBox="0 0 24 24"
          width="22"
          height="22"
          fill="none"
          stroke="currentColor"
          stroke-width="1.9"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-5v-6H10v6H5a1 1 0 0 1-1-1z" />
        </svg>
        <span>Home</span>
      </router-link>
      <router-link to="/orders" class="bottom-tab" :class="{ active: isOrders }">
        <svg
          class="tab-icon"
          viewBox="0 0 24 24"
          width="22"
          height="22"
          fill="none"
          stroke="currentColor"
          stroke-width="1.9"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M7 3h10a1 1 0 0 1 1 1v17l-3-2-3 2-3-2-3 2V4a1 1 0 0 1 1-1z" />
          <path d="M9 8h6M9 12h6" />
        </svg>
        <span>Orders</span>
      </router-link>
      <router-link to="/me" class="bottom-tab" :class="{ active: isMe }">
        <svg
          class="tab-icon"
          viewBox="0 0 24 24"
          width="22"
          height="22"
          fill="none"
          stroke="currentColor"
          stroke-width="1.9"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <circle cx="12" cy="8" r="3.6" />
          <path d="M5 21c0-3.6 3.1-6 7-6s7 2.4 7 6" />
        </svg>
        <span>Account</span>
      </router-link>
    </nav>

    <transition name="float-cart">
      <div v-if="showFloatCart" class="float-cart">
        <router-link to="/cart" class="float-cart-summary">
          <span class="float-cart-icon">
            <svg
              viewBox="0 0 24 24"
              width="22"
              height="22"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <circle cx="9" cy="20" r="1.4" />
              <circle cx="18" cy="20" r="1.4" />
              <path d="M3 4h2l2.2 11.2a1.6 1.6 0 0 0 1.6 1.3h8.6a1.6 1.6 0 0 0 1.6-1.3L21 8H6" />
            </svg>
            <span class="float-cart-count">{{ cart.totalNumber }}</span>
          </span>
          <span class="float-cart-text">
            <span class="float-cart-amount">{{ money(floatTotal) }}</span>
            <span class="float-cart-hint">View cart</span>
          </span>
        </router-link>
        <router-link to="/checkout" class="float-cart-checkout">Checkout</router-link>
      </div>
    </transition>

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
import { money } from '@/utils/format'

const PACK_FEE = 2

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()
const { isMobile } = useViewport()

const cartOpen = ref(false)
const drawerSize = computed(() => (isMobile.value ? '92%' : '380px'))

const isMenu = computed(() => route.path === '/' || ['/cart', '/checkout'].includes(route.path))
const isOrders = computed(() => route.path.startsWith('/orders'))
const isMe = computed(() => route.path === '/me' || route.path === '/address')
const floatTotal = computed(() => (Number(cart.totalAmount || 0) + PACK_FEE).toFixed(2))
const showFloatCart = computed(
  () => isMobile.value && cart.totalNumber > 0 && route.path === '/'
)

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

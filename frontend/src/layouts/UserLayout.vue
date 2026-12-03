<template>
  <div class="user-shell" :class="{ 'has-float': showFloatCart }">
    <header class="site-head">
      <div class="wrap site-head__inner">
        <router-link to="/" class="brand" aria-label="Kowloon Bites, home">
          <span class="brand-seal" aria-hidden="true">九</span>
          <span class="brand-word">
            Kowloon Bites
            <small>深水埗 · Hong Kong kitchen</small>
          </span>
        </router-link>

        <nav class="site-nav" aria-label="Shop">
          <router-link to="/" :class="{ 'is-active': isMenu }">Menu</router-link>
          <router-link to="/orders" :class="{ 'is-active': isOrders }">Orders</router-link>
          <router-link to="/me" :class="{ 'is-active': isMe }">Account</router-link>
        </nav>

        <div class="site-tools">
          <button type="button" class="cart-trigger" @click="cartOpen = true">
            <svg viewBox="0 0 20 20" width="15" height="15" fill="none" aria-hidden="true">
              <path
                d="M3 4h1.6l1.7 8.4a1 1 0 0 0 1 .8h7.1a1 1 0 0 0 1-.8L17 7H6"
                stroke="currentColor"
                stroke-width="1.3"
              />
              <circle cx="7.6" cy="16.4" r="0.9" fill="currentColor" />
              <circle cx="14.4" cy="16.4" r="0.9" fill="currentColor" />
            </svg>
            Cart
            <span v-if="cart.totalNumber" class="cart-trigger__count">{{ cart.totalNumber }}</span>
          </button>
          <button type="button" class="signout-link" @click="signOut">Sign out</button>
          <button
            type="button"
            class="icon-btn menu-toggle"
            aria-label="Open menu"
            @click="menuOpen = true"
          >
            <svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true">
              <path d="M3 6h14M3 10h14M3 14h14" stroke="currentColor" stroke-width="1.4" />
            </svg>
          </button>
        </div>
      </div>
    </header>

    <main>
      <router-view />
    </main>

    <footer class="closing">
      <div class="wrap">
        <div class="closing__top">
          <div class="closing__brand">
            <p class="eyebrow">九龍 · 深水埗</p>
            <h2>Kowloon Bites</h2>
            <p>
              A short menu, cooked when the ticket prints. Four dishes, one combo, and lemon tea
              brewed the way this city drinks it.
            </p>
          </div>

          <div class="closing__col">
            <h4>Visit</h4>
            <ul>
              <li>Kweilin Street</li>
              <li>Sham Shui Po, Kowloon</li>
              <li>Hong Kong</li>
            </ul>
          </div>

          <div class="closing__col">
            <h4>Hours</h4>
            <ul data-assumed="hours">
              <li>Daily 11:00 – 21:30</li>
              <li>Last order 21:00</li>
            </ul>
          </div>

          <div class="closing__col">
            <h4>Order</h4>
            <ul>
              <li><router-link to="/">The menu</router-link></li>
              <li><router-link to="/orders">Your orders</router-link></li>
              <li><router-link to="/address">Address book</router-link></li>
              <li><router-link to="/admin/login">Merchant console</router-link></li>
            </ul>
          </div>
        </div>

        <p class="closing__credits">{{ PHOTO_CREDIT }}</p>
        <div class="closing__bottom">
          <span>Course demo · DSC5003 Track 1</span>
          <span>Prices, stock and order state are decided by the backend.</span>
        </div>
      </div>
    </footer>

    <nav class="tab-bar" aria-label="Quick navigation">
      <router-link to="/" :class="{ 'is-active': isMenu }">
        <svg viewBox="0 0 20 20" width="19" height="19" fill="none" aria-hidden="true">
          <path d="M3 9l7-6 7 6v8h-5v-5H8v5H3z" stroke="currentColor" stroke-width="1.3" />
        </svg>
        Menu
      </router-link>
      <router-link to="/orders" :class="{ 'is-active': isOrders }">
        <svg viewBox="0 0 20 20" width="19" height="19" fill="none" aria-hidden="true">
          <path d="M6 3h8v14l-2-1.5L10 17l-2-1.5L6 17z" stroke="currentColor" stroke-width="1.3" />
          <path d="M8 7h4M8 10.5h4" stroke="currentColor" stroke-width="1.1" />
        </svg>
        Orders
      </router-link>
      <router-link to="/me" :class="{ 'is-active': isMe }">
        <svg viewBox="0 0 20 20" width="19" height="19" fill="none" aria-hidden="true">
          <circle cx="10" cy="7" r="3" stroke="currentColor" stroke-width="1.3" />
          <path d="M4 17c0-3 2.7-5 6-5s6 2 6 5" stroke="currentColor" stroke-width="1.3" />
        </svg>
        Account
      </router-link>
    </nav>

    <transition name="float">
      <router-link v-if="showFloatCart" to="/checkout" class="float-cart">
        <span class="float-cart__left">
          {{ money(totalWithPack(cart.totalAmount)) }}
          <span>{{ cart.totalNumber }} item{{ cart.totalNumber === 1 ? '' : 's' }}</span>
        </span>
        <span class="float-cart__go">Checkout</span>
      </router-link>
    </transition>

    <AppDrawer v-model="cartOpen" title="Your docket" eyebrow="Kowloon Bites">
      <CartPanel @navigate="cartOpen = false" />
    </AppDrawer>

    <Teleport to="body">
      <div v-if="menuOpen" class="mobile-menu" role="dialog" aria-modal="true" aria-label="Menu">
        <div class="mobile-menu__head">
          <span class="mobile-menu__brand">
            <span class="brand-seal" aria-hidden="true">九</span>
            <span class="mobile-menu__word">Kowloon Bites</span>
          </span>
          <button type="button" class="icon-btn" aria-label="Close menu" @click="menuOpen = false">
            <svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true">
              <path d="M4 4l12 12M16 4L4 16" stroke="currentColor" stroke-width="1.4" />
            </svg>
          </button>
        </div>
        <nav class="mobile-menu__nav">
          <router-link v-for="link in links" :key="link.to" :to="link.to" @click="menuOpen = false">
            <span>{{ link.label }}</span>
            <em>{{ link.cn }}</em>
          </router-link>
        </nav>
        <div class="mobile-menu__foot">
          <button type="button" class="btn btn--quiet btn--block" @click="signOut">Sign out</button>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppDrawer from '@/components/AppDrawer.vue'
import CartPanel from '@/components/CartPanel.vue'
import { getCart } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { useViewport } from '@/composables/useViewport'
import { money } from '@/utils/format'
import { totalWithPack } from '@/utils/pricing'
import { PHOTO_CREDIT } from '@/utils/photos'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()
const { isMobile } = useViewport()

const cartOpen = ref(false)
const menuOpen = ref(false)

const links = [
  { to: '/', label: 'Menu', cn: '菜单' },
  { to: '/orders', label: 'Orders', cn: '订单' },
  { to: '/me', label: 'Account', cn: '我的' }
]

const isMenu = computed(() => route.path === '/' || ['/cart', '/checkout'].includes(route.path))
const isOrders = computed(() => route.path.startsWith('/orders'))
const isMe = computed(() => route.path === '/me' || route.path === '/address')

// On the menu the bar waits until the hero's own buttons have scrolled away,
// so it never covers the first call to action. The docket is short enough that
// its checkout button sits at the fold, so the bar carries the action there.
const scrolled = ref(false)
const onScroll = () => {
  scrolled.value = window.scrollY > 360
}

const showFloatCart = computed(() => {
  if (!isMobile.value || cart.totalNumber === 0 || menuOpen.value) return false
  if (route.path === '/cart') return true
  return route.path === '/' && scrolled.value
})

watch(
  () => route.path,
  () => {
    scrolled.value = false
  }
)

onMounted(async () => {
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
  if (!auth.isUser) return
  try {
    cart.setCart(await getCart())
  } catch {
    /* the request layer already reported it */
  }
})

onBeforeUnmount(() => window.removeEventListener('scroll', onScroll))

function signOut() {
  menuOpen.value = false
  auth.logout()
  cart.clear()
  router.push('/login')
}
</script>

<style scoped>
.mobile-menu {
  position: fixed;
  inset: 0;
  z-index: 90;
  background: var(--paper);
  padding: 18px 20px 28px;
  display: flex;
  flex-direction: column;
  animation: menu-in 220ms var(--ease) both;
}

@keyframes menu-in {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
}

.mobile-menu__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.mobile-menu__brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.mobile-menu__word {
  font-family: var(--font-display);
  font-size: 19px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.mobile-menu__nav {
  display: flex;
  flex-direction: column;
  margin-top: 12px;
}

.mobile-menu__nav a {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 18px 0;
  border-bottom: 1px solid var(--line);
  font-family: var(--font-display);
  font-size: 30px;
  font-weight: 600;
  letter-spacing: -0.02em;
}

.mobile-menu__nav em {
  font-family: var(--font-sans);
  font-size: 12px;
  font-style: normal;
  color: var(--muted);
}

.mobile-menu__foot {
  margin-top: auto;
}

.float-enter-active,
.float-leave-active {
  transition:
    opacity 200ms var(--ease),
    transform 200ms var(--ease);
}

.float-enter-from,
.float-leave-to {
  opacity: 0;
  transform: translateY(10px);
}
</style>

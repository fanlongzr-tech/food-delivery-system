<template>
  <div class="page">
    <div class="wrap page--narrow">
      <header class="page-head">
        <div>
          <p class="eyebrow">Account</p>
          <h1>Hello, {{ firstName }}.</h1>
        </div>
      </header>

      <div class="account-head">
        <div class="account-seal" aria-hidden="true">{{ initials(auth.user?.name) }}</div>
        <div>
          <div style="font-family: var(--font-display); font-size: 24px; font-weight: 600">
            {{ auth.user?.name || 'Guest' }}
          </div>
          <div class="muted small">{{ auth.user?.phone }}</div>
          <div class="micro faint">Customer #{{ auth.user?.id }}</div>
        </div>
      </div>

      <nav class="account-links" aria-label="Account">
        <router-link to="/orders" class="account-link">
          <strong>Your orders</strong>
          <span>History and receipts →</span>
        </router-link>
        <router-link to="/address" class="account-link">
          <strong>Address book</strong>
          <span>Where the rider goes →</span>
        </router-link>
        <router-link to="/cart" class="account-link">
          <strong>The docket</strong>
          <span>{{ plural(cart.totalNumber, 'item') }} →</span>
        </router-link>
        <router-link to="/admin/login" class="account-link">
          <strong>Merchant console</strong>
          <span>Staff only →</span>
        </router-link>
      </nav>

      <section class="panel" style="margin-top: 32px">
        <div class="panel__head"><h3>About this demo</h3></div>
        <p class="small muted" style="line-height: 1.7; max-width: 62ch">
          Customer sign-in is simulated for coursework: the server exchanges a phone number for a
          token instead of verifying an SMS code. Everything else is the real flow — the Spring Boot
          backend prices the order, holds the stock in one transaction, and issues the order number.
        </p>
      </section>

      <button type="button" class="btn btn--quiet btn--block" style="margin-top: 28px" @click="signOut">
        Sign out
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { initials, plural } from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const firstName = computed(() => String(auth.user?.name || 'there').split(' ')[0])

function signOut() {
  auth.logout()
  cart.clear()
  router.push('/login')
}
</script>

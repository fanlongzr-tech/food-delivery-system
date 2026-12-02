<template>
  <div class="page page-narrow">
    <div class="section-title">
      <div>
        <div class="eyebrow">Account</div>
        <h2>Hello, {{ auth.user?.name || 'there' }}</h2>
      </div>
    </div>

    <div class="profile-card">
      <div class="profile-avatar">{{ initials(auth.user?.name) }}</div>
      <div>
        <div style="font-size: 20px; font-weight: 800">{{ auth.user?.name }}</div>
        <div class="muted">{{ auth.user?.phone }}</div>
        <div class="muted" style="font-size: 12px; margin-top: 4px">
          Customer #{{ auth.user?.id }}
        </div>
      </div>
    </div>

    <div class="stack" style="margin-top: 18px">
      <router-link to="/orders" class="profile-link">
        <span>My orders</span>
        <span class="muted">View history →</span>
      </router-link>
      <router-link to="/address" class="profile-link">
        <span>Address book</span>
        <span class="muted">Manage delivery addresses →</span>
      </router-link>
      <router-link to="/cart" class="profile-link">
        <span>Cart</span>
        <span class="muted">{{ cart.totalNumber }} items →</span>
      </router-link>
      <router-link to="/admin/login" class="profile-link">
        <span>Merchant console</span>
        <span class="muted">Staff only →</span>
      </router-link>
    </div>

    <div class="panel" style="margin-top: 18px">
      <div class="panel-title">About this demo</div>
      <p class="admin-note">
        Customer login is simulated for development. The app talks to the Spring Boot backend at
        <code>/api/user/**</code>; money and stock decisions are made server-side. Search, address
        management, keyset order history, dark mode and the responsive menu are included in v1.1.0.
      </p>
    </div>

    <el-button style="margin-top: 18px; width: 100%" @click="signOut">Sign out</el-button>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { initials } from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

function signOut() {
  auth.logout()
  cart.clear()
  router.push('/login')
}
</script>

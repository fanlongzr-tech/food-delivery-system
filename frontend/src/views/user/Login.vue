<template>
  <div class="auth">
    <div class="auth__photo">
      <img src="/photos/chapter-cut.jpg" alt="Char siu and crisp pork belly on the cutting bench" />
    </div>

    <div class="auth__panel">
      <div class="auth__card" data-enter>
        <router-link to="/" class="brand">
          <span class="brand-seal" aria-hidden="true">九</span>
          <span class="brand-word">
            Kowloon Bites
            <small>Sham Shui Po · Hong Kong</small>
          </span>
        </router-link>

        <h1>Your table,<br />your docket.</h1>
        <p class="lede">
          Sign in with the phone number on your account. This demo skips the SMS code — production
          would exchange a WeChat or SMS code for the same token.
        </p>

        <form class="auth__form" @submit.prevent="submit">
          <label class="field">
            <span class="field-label">Phone number</span>
            <input
              v-model="phone"
              class="input"
              inputmode="numeric"
              autocomplete="tel"
              placeholder="138 0000 0000"
              aria-label="Phone number"
            />
          </label>
          <button type="submit" class="btn btn--primary btn--block" :disabled="loading">
            {{ loading ? 'Signing in…' : 'Continue' }}
          </button>
        </form>

        <p class="quick-users__label">Demo accounts · choose one to sign in</p>

        <div class="quick-users">
          <button
            v-for="user in seedUsers"
            :key="user.phone"
            type="button"
            class="quick-user"
            @click="quickLogin(user)"
          >
            {{ user.name }}
            <span>{{ user.phone }}</span>
          </button>
        </div>

        <p class="auth__foot">
          Staff member?
          <router-link to="/admin/login">Open the merchant console</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCart, login } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { toast } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const seedUsers = [
  { name: 'Alice Chen', phone: '13800138001' },
  { name: 'Bob Li', phone: '13800138002' }
]

const phone = ref('')
const loading = ref(false)

async function quickLogin(user) {
  phone.value = user.phone
  await submit()
}

async function submit() {
  const value = phone.value.trim()
  if (!value) {
    toast.warning('Enter the phone number on your account')
    return
  }
  if (loading.value) return
  loading.value = true
  try {
    const payload = await login({ phone: value })
    auth.setUserLogin(payload)
    try {
      cart.setCart(await getCart())
    } catch {
      cart.clear()
    }
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect)
  } catch {
    /* reported by the request layer */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth">
    <div class="auth__photo">
      <img src="/photos/chapter-goose.jpg" alt="Roast geese hanging in a Hong Kong shop window" />
    </div>

    <div class="auth__panel">
      <div class="auth__card" data-enter>
        <div class="brand">
          <span class="brand-seal" aria-hidden="true">九</span>
          <span class="brand-word">
            Kowloon Bites
            <small>Merchant console</small>
          </span>
        </div>

        <h1>The pass.</h1>
        <p class="lede">
          Today's tickets, the menu book and the stock count. Sign in with the staff account issued
          by the owner.
        </p>

        <form class="auth__form" @submit.prevent="submit">
          <label class="field">
            <span class="field-label">Username</span>
            <input
              v-model="username"
              class="input"
              autocomplete="username"
              aria-label="Username"
            />
          </label>
          <label class="field">
            <span class="field-label">Password</span>
            <input
              v-model="password"
              class="input"
              type="password"
              autocomplete="current-password"
              aria-label="Password"
            />
          </label>
          <button type="submit" class="btn btn--primary btn--block" :disabled="loading">
            {{ loading ? 'Signing in…' : 'Sign in' }}
          </button>
        </form>

        <p class="auth__foot">
          Customer?
          <router-link to="/login">Go to the shop</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminLogin } from '@/api/admin'
import { useAuthStore } from '@/stores/auth'
import { toast } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const loading = ref(false)

async function submit() {
  if (!username.value.trim() || !password.value) {
    toast.warning('Enter your username and password')
    return
  }
  if (loading.value) return
  loading.value = true
  try {
    const payload = await adminLogin({
      username: username.value.trim(),
      password: password.value
    })
    auth.setAdminLogin(payload)
    const redirect =
      typeof route.query.redirect === 'string' ? route.query.redirect : '/admin/dashboard'
    router.replace(redirect)
  } catch {
    /* reported by the request layer */
  } finally {
    loading.value = false
  }
}
</script>

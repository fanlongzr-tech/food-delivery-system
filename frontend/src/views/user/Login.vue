<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-brand">
        <span class="brand-mark">KB</span>
        <div>
          <strong>Kowloon Bites</strong>
          <div class="muted" style="font-size: 12px">Customer app</div>
        </div>
      </div>

      <h1>Good food, fast.</h1>
      <p class="lead">
        Sign in with the phone number on your account. This is the simulated development login
        described in the Part C design; production would exchange a WeChat code instead.
      </p>

      <el-form @submit.prevent="submit">
        <el-form-item>
          <el-input
            v-model="phone"
            size="large"
            placeholder="Phone number"
            inputmode="numeric"
            clearable
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="submit">
          Continue
        </el-button>
      </el-form>

      <div class="quick-users">
        <button
          v-for="user in seedUsers"
          :key="user.phone"
          type="button"
          class="quick-user"
          @click="quickLogin(user)"
        >
          {{ user.name }} · {{ user.phone }}
        </button>
      </div>

      <div class="login-footnote">
        Staff member?
        <router-link to="/admin/login" style="color: var(--brand-dark); font-weight: 700">
          Open the merchant console
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCart, login } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const seedUsers = [
  { name: 'Alice Chen', phone: '13800138001' },
  { name: 'Bob Li', phone: '13800138002' }
]

const phone = ref('13800138001')
const loading = ref(false)

async function quickLogin(user) {
  phone.value = user.phone
  await submit()
}

async function submit() {
  const value = phone.value.trim()
  if (!value) {
    ElMessage.warning('Enter a phone number')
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
    // Interceptor shows the message.
  } finally {
    loading.value = false
  }
}
</script>

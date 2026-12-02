<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-brand">
        <span class="brand-mark">KB</span>
        <div>
          <strong>Kowloon Bites</strong>
          <div class="muted" style="font-size: 12px">Merchant console</div>
        </div>
      </div>

      <h1>Kitchen control.</h1>
      <p class="lead">
        Sign in to see today's orders, accept new tickets and move them through preparation and
        delivery.
      </p>

      <el-form @submit.prevent="submit">
        <el-form-item>
          <el-input v-model="username" size="large" placeholder="Username" clearable />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="password"
            size="large"
            type="password"
            show-password
            placeholder="Password"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="submit">
          Sign in
        </el-button>
      </el-form>

      <div class="login-footnote">
        Seed account: <code>admin</code> / <code>123456</code>.
        <br />
        Customer?
        <router-link to="/login" style="color: var(--brand-dark); font-weight: 700">
          Go to the shop
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminLogin } from '@/api/admin'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const username = ref('admin')
const password = ref('123456')
const loading = ref(false)

async function submit() {
  if (!username.value.trim() || !password.value) {
    ElMessage.warning('Enter username and password')
    return
  }
  if (loading.value) return
  loading.value = true
  try {
    const payload = await adminLogin({ username: username.value.trim(), password: password.value })
    auth.setAdminLogin(payload)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/admin/dashboard'
    router.replace(redirect)
  } catch {
    // Interceptor shows the message.
  } finally {
    loading.value = false
  }
}
</script>

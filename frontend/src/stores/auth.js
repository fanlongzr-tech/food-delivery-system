import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

const STORAGE_KEY = 'food-delivery.auth'

function loadSaved() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const saved = loadSaved()
  const token = ref(saved?.token || '')
  const role = ref(saved?.role || '')
  const user = ref(saved?.user || null)
  const displayName = ref(saved?.displayName || '')

  const isUser = computed(() => Boolean(token.value && role.value === 'USER'))
  const isAdmin = computed(() => Boolean(token.value && role.value === 'ADMIN'))

  function persist() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({
      token: token.value,
      role: role.value,
      user: user.value,
      displayName: displayName.value
    }))
  }

  function setUserLogin(payload) {
    token.value = payload.token
    role.value = payload.role
    user.value = payload.user
    displayName.value = payload.user?.name || ''
    persist()
  }

  function setAdminLogin(payload) {
    token.value = payload.token
    role.value = payload.role
    user.value = null
    displayName.value = payload.name || payload.username || 'Staff'
    persist()
  }

  function logout() {
    token.value = ''
    role.value = ''
    user.value = null
    displayName.value = ''
    localStorage.removeItem(STORAGE_KEY)
  }

  return { token, role, user, displayName, isUser, isAdmin, setUserLogin, setAdminLogin, logout }
})

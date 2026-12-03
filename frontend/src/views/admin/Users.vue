<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Customers</h1>
        <p class="console-head__sub">Look up an account by the phone number on it.</p>
      </div>
    </div>

    <div class="toolbar">
      <input
        v-model="phone"
        class="input"
        placeholder="Exact phone number"
        inputmode="numeric"
        aria-label="Phone number"
        @input="runSearch"
        @keyup.enter="searchNow"
      />
      <button type="button" class="btn btn--quiet btn--small" @click="searchNow">Search</button>
      <button type="button" class="btn btn--text" @click="reset">Reset</button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="4" />

    <div v-else-if="searched" class="table-wrap">
      <table class="data">
        <thead>
          <tr>
            <th style="width: 90px">ID</th>
            <th>Name</th>
            <th style="width: 180px">Phone</th>
            <th style="width: 180px">Joined</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td class="mono muted">{{ user.id }}</td>
            <td><strong>{{ user.name }}</strong></td>
            <td class="mono">{{ user.phone }}</td>
            <td class="micro muted">{{ formatTime(user.createTime) }}</td>
          </tr>
          <tr v-if="!users.length">
            <td colspan="4">
              <p class="console-empty">No customer uses that phone number.</p>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-else class="search-hint">
      <p class="eyebrow">Search</p>
      <h3>One number, one account.</h3>
      <p class="small muted">
        The lookup is an exact match on the phone number — the same key the customer signs in with.
      </p>
      <button type="button" class="btn btn--text search-hint__try" @click="fill('13800138001')">
        Try 13800138001
      </button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import { getUsersByPhone } from '@/api/admin'
import { useDebounce } from '@/composables/useDebounce'
import { formatTime } from '@/utils/format'

const phone = ref('')
const users = ref([])
const loading = ref(false)
const searched = ref(false)
const runSearch = useDebounce(search, 350)

onMounted(() => {
  searched.value = false
})

function searchNow() {
  runSearch.cancel()
  search()
}

async function search() {
  if (!phone.value.trim()) {
    users.value = []
    searched.value = false
    return
  }
  loading.value = true
  searched.value = true
  try {
    users.value = await getUsersByPhone(phone.value.trim())
  } catch {
    users.value = []
  } finally {
    loading.value = false
  }
}

function reset() {
  runSearch.cancel()
  phone.value = ''
  users.value = []
  searched.value = false
}

function fill(value) {
  phone.value = value
  searchNow()
}
</script>

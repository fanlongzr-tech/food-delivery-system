<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Support</div>
        <h2>Customers</h2>
      </div>
    </div>

    <div class="admin-toolbar">
      <el-input
        v-model="phone"
        placeholder="Exact phone number (Q7)"
        clearable
        style="width: 260px"
        @keyup.enter="search"
      />
      <el-button @click="search">Search</el-button>
      <el-button text @click="reset">Reset</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="4" animated />

    <div v-else class="table-card">
      <el-table v-if="users.length" :data="users" row-key="id" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="Name" min-width="160" />
        <el-table-column prop="phone" label="Phone" width="150" />
        <el-table-column label="Joined" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>
      <div v-else class="empty-state">
        <h3>{{ searched ? 'No customer found' : 'Search a customer' }}</h3>
        <p>{{ searched ? 'Q7 uses an exact phone match.' : 'Enter the phone number on the account.' }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getUsersByPhone } from '@/api/admin'
import { formatTime } from '@/utils/format'

const phone = ref('')
const users = ref([])
const loading = ref(false)
const searched = ref(false)

onMounted(() => {
  searched.value = false
})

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
  phone.value = ''
  users.value = []
  searched.value = false
}
</script>

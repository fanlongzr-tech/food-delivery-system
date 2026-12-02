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
        @input="runSearch"
        @keyup.enter="searchNow"
      />
      <el-button @click="searchNow">Search</el-button>
      <el-button text @click="reset">Reset</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="4" />

    <div v-else-if="isMobile" class="stack">
      <article v-for="user in users" :key="user.id" class="admin-item-card">
        <div class="admin-item-head">
          <strong>{{ user.name }}</strong>
          <span class="muted">#{{ user.id }}</span>
        </div>
        <div class="admin-item-meta">
          <span>{{ user.phone }}</span>
          <span>Joined {{ formatTime(user.createTime) }}</span>
        </div>
      </article>
      <EmptyState
        v-if="!users.length"
        class="surface"
        :title="searched ? 'No customer found' : 'Search a customer'"
        :description="
          searched ? 'Q7 uses an exact phone match.' : 'Enter the phone number on the account.'
        "
      />
    </div>

    <div v-else class="table-card">
      <el-table :data="users" row-key="id" style="width: 100%">
        <template #empty>
          <EmptyState
            :title="searched ? 'No customer found' : 'Search a customer'"
            :description="
              searched ? 'Q7 uses an exact phone match.' : 'Enter the phone number on the account.'
            "
          />
        </template>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="Name" min-width="160" />
        <el-table-column prop="phone" label="Phone" width="150" />
        <el-table-column label="Joined" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import { getUsersByPhone } from '@/api/admin'
import { useDebounce } from '@/composables/useDebounce'
import { useViewport } from '@/composables/useViewport'
import { formatTime } from '@/utils/format'

const { isMobile } = useViewport()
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
</script>

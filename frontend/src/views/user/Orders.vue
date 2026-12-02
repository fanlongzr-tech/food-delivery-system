<template>
  <div class="page">
    <div class="section-title">
      <div>
        <div class="eyebrow">History</div>
        <h2>My orders</h2>
      </div>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <div class="filter-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        class="filter-tab"
        :class="{ active: active === tab.value }"
        @click="active = tab.value"
      >
        {{ tab.label }}
      </button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />

    <template v-else>
      <div v-if="filtered.length" class="stack">
        <article
          v-for="order in filtered"
          :key="order.id"
          class="order-card"
          @click="router.push(`/orders/${order.id}`)"
        >
          <div class="order-head">
            <div>
              <div style="font-weight: 800">{{ order.number }}</div>
              <div class="muted" style="font-size: 12px; margin-top: 2px">
                {{ formatTime(order.orderTime) }}
              </div>
            </div>
            <StatusTag :status="order.status" />
          </div>
          <div class="order-meta">
            <span>{{ order.consignee }}</span>
            <span>{{ order.payStatus === 1 ? 'Paid' : 'Unpaid' }}</span>
          </div>
          <div class="order-foot">
            <span class="muted" style="font-size: 12px">Tap to open the receipt</span>
            <span class="price">{{ money(order.amount) }}</span>
          </div>
        </article>
      </div>

      <div v-else class="surface empty-state">
        <h3>No orders here</h3>
        <p>{{ active === 'all' ? "You haven't placed an order yet." : 'Nothing matches this status.' }}</p>
        <el-button type="primary" style="margin-top: 16px" @click="router.push('/')">
          Browse the menu
        </el-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import StatusTag from '@/components/StatusTag.vue'
import { getOrders } from '@/api/user'
import { formatTime, money } from '@/utils/format'

const router = useRouter()
const orders = ref([])
const loading = ref(true)
const active = ref('all')

const tabs = [
  { value: 'all', label: 'All' },
  { value: 1, label: 'Pending payment' },
  { value: 2, label: 'New' },
  { value: 3, label: 'Preparing' },
  { value: 4, label: 'Delivering' },
  { value: 5, label: 'Completed' },
  { value: 6, label: 'Cancelled' }
]

const filtered = computed(() => {
  if (active.value === 'all') return orders.value
  return orders.value.filter((order) => order.status === active.value)
})

onMounted(load)

async function load() {
  loading.value = true
  try {
    const data = await getOrders({ page: 1, size: 100 })
    orders.value = data.records || []
  } catch {
    orders.value = []
  } finally {
    loading.value = false
  }
}
</script>

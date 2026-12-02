<template>
  <div class="page">
    <div class="section-title">
      <div>
        <div class="eyebrow">History</div>
        <h2>My orders</h2>
      </div>
      <el-button text :loading="loading" @click="refresh">Refresh</el-button>
    </div>

    <div class="mini-stats">
      <div class="mini-stat">
        <strong>{{ stats.completedOrders }}</strong>
        <span>completed orders</span>
      </div>
      <div class="mini-stat">
        <strong>{{ money(stats.totalSpent) }}</strong>
        <span>lifetime spend · Q12</span>
      </div>
    </div>

    <div class="filter-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        class="filter-tab"
        :class="{ active: active === tab.value }"
        @click="selectTab(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <el-skeleton v-if="!loaded && loading" :rows="5" animated />

    <template v-else>
      <div v-if="items.length" class="stack">
        <article
          v-for="order in items"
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

        <div ref="sentinel" style="height: 1px"></div>

        <div v-if="hasMore" style="text-align: center; padding: 10px 0">
          <el-button text :loading="loading" @click="loadMore()">Load more</el-button>
        </div>
        <div v-else class="muted" style="text-align: center; font-size: 12px; padding: 10px 0">
          End of history
        </div>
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
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import StatusTag from '@/components/StatusTag.vue'
import { getOrders, getUserStats } from '@/api/user'
import { useInfiniteList } from '@/composables/useInfiniteList'
import { formatTime, money } from '@/utils/format'

const router = useRouter()
const active = ref('all')
const stats = ref({ completedOrders: 0, totalSpent: 0 })
const sentinel = ref(null)
let observer = null

const tabs = [
  { value: 'all', label: 'All' },
  { value: 1, label: 'Pending payment' },
  { value: 2, label: 'New' },
  { value: 3, label: 'Preparing' },
  { value: 4, label: 'Delivering' },
  { value: 5, label: 'Completed' },
  { value: 6, label: 'Cancelled' }
]

const { items, hasMore, loading, loaded, loadMore, reset } = useInfiniteList((cursor) =>
  getOrders({
    mode: 'keyset',
    size: 10,
    cursor,
    status: active.value === 'all' ? undefined : active.value
  })
)

onMounted(async () => {
  await Promise.all([reset(), loadStats()])
  await nextTick()
  observer = new IntersectionObserver(
    (entries) => {
      if (entries.some((entry) => entry.isIntersecting)) {
        loadMore()
      }
    },
    { rootMargin: '160px' }
  )
  observeSentinel()
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})

watch(sentinel, () => observeSentinel())

function observeSentinel() {
  if (!observer) return
  observer.disconnect()
  if (sentinel.value) {
    observer.observe(sentinel.value)
  }
}

async function loadStats() {
  try {
    stats.value = await getUserStats()
  } catch {
    stats.value = { completedOrders: 0, totalSpent: 0 }
  }
}

function selectTab(value) {
  if (active.value === value) return
  active.value = value
  reset()
}

async function refresh() {
  await Promise.all([reset(), loadStats()])
}
</script>

<template>
  <div class="page">
    <div class="wrap page--narrow">
      <header class="page-head">
        <div>
          <p class="eyebrow">History</p>
          <h1>Your orders</h1>
        </div>
        <div class="page-head__aside">
          <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="refresh">
            Refresh
          </button>
        </div>
      </header>

      <div class="stats-strip">
        <div>
          <strong>{{ stats.completedOrders }}</strong>
          <span>{{ stats.completedOrders === 1 ? 'Completed order' : 'Completed orders' }}</span>
        </div>
        <div>
          <strong>{{ money(stats.totalSpent) }}</strong>
          <span>Lifetime spend</span>
        </div>
      </div>

      <div class="filter-row" role="tablist" aria-label="Filter orders">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          role="tab"
          class="filter-chip"
          :class="{ 'is-active': active === tab.value }"
          :aria-selected="active === tab.value"
          @click="selectTab(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <PageSkeleton v-if="!loaded && loading" :count="4" />

      <template v-else>
        <div v-if="items.length">
          <router-link
            v-for="order in items"
            :key="order.id"
            :to="`/orders/${order.id}`"
            class="order-row"
          >
            <div>
              <div class="order-row__number">{{ order.number }}</div>
              <div class="order-row__meta">
                {{ formatTime(order.orderTime) }} · {{ order.consignee }} ·
                {{ order.payStatus === 1 ? 'Paid' : 'Unpaid' }}
              </div>
            </div>
            <StatusTag :status="order.status" />
            <div class="order-row__amount">{{ money(order.amount) }}</div>
            <span class="order-row__chev" aria-hidden="true">→</span>
          </router-link>

          <div ref="sentinel" style="height: 1px"></div>

          <div v-if="hasMore" class="load-more">
            <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="loadMore()">
              {{ loading ? 'Loading…' : 'Load more' }}
            </button>
          </div>
          <p v-else class="end-note">End of history</p>
        </div>

        <EmptyState
          v-else
          :title="active === 'all' ? 'No orders yet' : 'Nothing in this status'"
          :description="emptyDescription"
        >
          <template #actions>
            <router-link to="/" class="btn btn--primary">Browse the menu</router-link>
          </template>
        </EmptyState>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getOrders, getUserStats } from '@/api/user'
import { useInfiniteList } from '@/composables/useInfiniteList'
import { formatTime, money } from '@/utils/format'

const active = ref('all')
const stats = ref({ completedOrders: 0, totalSpent: 0 })
const sentinel = ref(null)
let observer = null

const emptyDescription = computed(() =>
  active.value === 'all'
    ? 'The first order is the hardest. The menu is one screen away.'
    : 'Try another status, or place a new order.'
)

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
      if (entries.some((entry) => entry.isIntersecting)) loadMore()
    },
    { rootMargin: '160px' }
  )
  observeSentinel()
})

onUnmounted(() => observer?.disconnect())

watch(sentinel, () => observeSentinel())

function observeSentinel() {
  if (!observer) return
  observer.disconnect()
  if (sentinel.value) observer.observe(sentinel.value)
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

<style scoped>
.load-more {
  display: flex;
  justify-content: center;
  padding: 22px 0 8px;
}

.end-note {
  text-align: center;
  padding: 22px 0 8px;
  font-size: 10.5px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--faint);
}
</style>

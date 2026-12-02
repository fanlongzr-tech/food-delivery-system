<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Live snapshot</div>
        <h2>Today at a glance</h2>
      </div>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <PageSkeleton v-if="loading" variant="detail" />

    <template v-else>
      <div class="stat-grid">
        <div class="stat-card accent">
          <div class="stat-label">Today orders</div>
          <div class="stat-value">{{ stats.todayOrders }}</div>
          <div class="stat-note">Created since midnight</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Revenue today</div>
          <div class="stat-value">{{ money(stats.todayRevenue) }}</div>
          <div class="stat-note">Paid orders, not cancelled</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">Awaiting acceptance</div>
          <div class="stat-value">{{ stats.pendingOrders }}</div>
          <div class="stat-note">Status 2 queue</div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-title">Top dishes · last 30 days</div>
        <SalesBarChart v-if="topRows.length" :rows="topRows" metric="quantity" :height="280" />
        <EmptyState
          v-else
          title="No completed sales yet"
          description="Completed orders will populate this chart."
        />
      </div>

      <div class="panel">
        <div class="panel-title">Daily sales snapshot</div>
        <p class="admin-note">
          Rebuilds <code>daily_sales_summary</code> with <code>INSERT ... ON DUPLICATE KEY UPDATE</code>.
          Use it after completing orders, then compare live and pre-aggregated queries on the Sales page.
        </p>
        <div class="row" style="margin-top: 12px; flex-wrap: wrap">
          <el-button :loading="refreshing" @click="doRefresh">Refresh daily_sales_summary</el-button>
          <el-button text @click="router.push('/admin/orders')">Open order board →</el-button>
          <el-button text @click="router.push('/admin/sales')">Sales &amp; EXPLAIN →</el-button>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import SalesBarChart from '@/components/SalesBarChart.vue'
import { getDailySales, getDashboard, refreshSales } from '@/api/admin'
import { money } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const refreshing = ref(false)
const stats = reactive({ todayOrders: 0, todayRevenue: 0, pendingOrders: 0 })
const topRows = ref([])

const iso = (date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`

onMounted(load)

async function load() {
  loading.value = true
  const today = new Date()
  const from = new Date(today)
  from.setDate(from.getDate() - 29)
  const [statsResult, salesResult] = await Promise.allSettled([
    getDashboard(),
    getDailySales({ source: 'live', from: iso(from), to: iso(today) })
  ])
  if (statsResult.status === 'fulfilled') {
    stats.todayOrders = statsResult.value.todayOrders
    stats.todayRevenue = statsResult.value.todayRevenue
    stats.pendingOrders = statsResult.value.pendingOrders
  }
  topRows.value = salesResult.status === 'fulfilled' ? salesResult.value : []
  loading.value = false
}

async function doRefresh() {
  refreshing.value = true
  try {
    const rows = await refreshSales()
    ElMessage.success(`daily_sales_summary refreshed (${rows} rows)`)
  } catch {
    // Interceptor shows the message.
  } finally {
    refreshing.value = false
  }
}
</script>

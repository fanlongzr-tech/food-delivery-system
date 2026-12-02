<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Live snapshot</div>
        <h2>Today at a glance</h2>
      </div>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="4" animated />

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
        <div class="panel-title">Pre-aggregation</div>
        <p class="admin-note">
          Runs the <code>INSERT ... ON DUPLICATE KEY UPDATE</code> from
          <code>sql/02_views_and_queries.sql</code> Part 3. Use it after completing orders; M1 adds
          the live vs. pre-aggregated comparison and EXPLAIN panel.
        </p>
        <div class="row" style="margin-top: 12px; flex-wrap: wrap">
          <el-button :loading="refreshing" @click="doRefresh">Refresh daily_sales_summary</el-button>
          <el-button text @click="router.push('/admin/orders')">Open order board →</el-button>
        </div>
      </div>

      <div class="panel">
        <div class="panel-title">M0 scope</div>
        <p class="admin-note">
          Overview, order board and menu/checkout are implemented. Category, dish, setmeal and
          employee management, sales charts and EXPLAIN are scheduled for M1.
        </p>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getDashboard, refreshSales } from '@/api/admin'
import { money } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const refreshing = ref(false)
const stats = reactive({ todayOrders: 0, todayRevenue: 0, pendingOrders: 0 })

onMounted(load)

async function load() {
  loading.value = true
  try {
    const data = await getDashboard()
    stats.todayOrders = data.todayOrders
    stats.todayRevenue = data.todayRevenue
    stats.pendingOrders = data.pendingOrders
  } catch {
    // Interceptor shows the message.
  } finally {
    loading.value = false
  }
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

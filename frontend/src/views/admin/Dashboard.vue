<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Today at a glance</h1>
        <p class="console-head__sub">A live read of the pass — orders, money and the queue.</p>
      </div>
      <div class="console-head__actions">
        <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="load">
          Refresh
        </button>
      </div>
    </div>

    <PageSkeleton v-if="loading" :count="3" />

    <template v-else>
      <div class="stat-grid">
        <div class="stat-block">
          <span class="stat-block__label">Orders today</span>
          <strong class="stat-block__value">{{ stats.todayOrders }}</strong>
          <span class="stat-block__note">Created since midnight</span>
        </div>
        <div class="stat-block">
          <span class="stat-block__label">Revenue today</span>
          <strong class="stat-block__value">{{ money(stats.todayRevenue) }}</strong>
          <span class="stat-block__note">Paid, not cancelled</span>
        </div>
        <div class="stat-block">
          <span class="stat-block__label">Awaiting acceptance</span>
          <strong class="stat-block__value">{{ stats.pendingOrders }}</strong>
          <span class="stat-block__note">Status 2 queue</span>
        </div>
      </div>

      <section class="block">
        <div class="block__head">
          <h3>Top dishes · last 30 days</h3>
          <span class="micro muted">Units sold</span>
        </div>
        <SalesBarChart v-if="topRows.length" :rows="topRows" metric="quantity" :height="270" />
        <p v-else class="console-empty">No completed sales yet. Complete an order to fill this chart.</p>
      </section>

      <section class="block">
        <div class="block__head">
          <h3>Daily summary</h3>
          <span class="micro muted">daily_sales_summary</span>
        </div>
        <p class="block__note">
          Rebuilds the pre-aggregated table with <code>INSERT … ON DUPLICATE KEY UPDATE</code>. Run
          it after completing orders, then compare live and pre-aggregated queries on the sales page.
        </p>
        <div class="row" style="margin-top: 16px; flex-wrap: wrap">
          <button type="button" class="btn btn--quiet btn--small" :disabled="refreshing" @click="doRefresh">
            {{ refreshing ? 'Rebuilding…' : 'Rebuild summary' }}
          </button>
          <router-link to="/admin/orders" class="btn btn--text">Open the order board →</router-link>
          <router-link to="/admin/sales" class="btn btn--text">Sales &amp; query plans →</router-link>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import SalesBarChart from '@/components/SalesBarChart.vue'
import { getDailySales, getDashboard, refreshSales } from '@/api/admin'
import { money } from '@/utils/format'
import { toast } from '@/utils/toast'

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
    toast.success(`Summary rebuilt · ${rows} rows`)
  } catch {
    /* reported by the request layer */
  } finally {
    refreshing.value = false
  }
}
</script>

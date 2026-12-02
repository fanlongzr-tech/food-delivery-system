<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Analytics</div>
        <h2>Sales &amp; query plans</h2>
      </div>
      <el-button text :loading="loading" @click="load">Refresh</el-button>
    </div>

    <div class="admin-toolbar">
      <el-date-picker
        v-model="range"
        type="daterange"
        value-format="YYYY-MM-DD"
        range-separator="to"
        start-placeholder="From"
        end-placeholder="To"
        style="width: 280px"
        @change="load"
      />
      <el-radio-group v-model="source" @change="load">
        <el-radio-button value="live">Live JOIN · Q15a</el-radio-button>
        <el-radio-button value="preagg">Pre-aggregated · Q15b</el-radio-button>
      </el-radio-group>
      <span class="spacer"></span>
      <el-button :loading="refreshing" @click="refresh">Refresh daily_sales_summary</el-button>
    </div>

    <div class="admin-note" style="margin-bottom: 12px">
      Pre-aggregated rows are a snapshot. Complete orders, run the refresh button, then compare the
      two sources. Live JOIN always reflects the current completed orders.
    </div>

    <PageSkeleton v-if="loading" variant="table" :count="5" />

    <template v-else>
      <div v-if="rows.length" class="panel" style="margin-bottom: 16px">
        <div class="panel-title">Units sold by dish · top {{ Math.min(rows.length, 10) }}</div>
        <SalesBarChart :rows="rows" metric="quantity" :height="chartHeight" />
      </div>

      <div class="table-card">
        <el-table :data="rows" row-key="dishId" style="width: 100%">
          <template #empty>
            <EmptyState
              title="No completed sales in this range"
              description="Complete an order, or refresh the pre-aggregation table."
            />
          </template>
          <el-table-column prop="categoryId" label="Category" width="100" />
          <el-table-column prop="dishName" label="Dish" min-width="180" />
          <el-table-column prop="totalOrders" label="Orders" width="90" />
          <el-table-column prop="totalQuantity" label="Units" width="90" />
          <el-table-column label="Revenue" width="120">
            <template #default="{ row }">
              <span class="price">{{ money(row.totalRevenue) }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>

    <div class="panel" style="margin-top: 16px">
      <div class="panel-title">Q14 · one dish, lifetime</div>
      <div class="row">
        <el-input-number v-model="dishId" :min="1" :max="999999" />
        <el-button :loading="dishLoading" @click="loadDishSales">Load dish sales</el-button>
        <span v-if="dishSales" style="margin-left: 8px">
          <strong>{{ dishSales.unitsSold }}</strong> units ·
          <span class="price">{{ money(dishSales.grossRevenue) }}</span>
        </span>
      </div>
    </div>

    <div class="panel" style="margin-top: 16px">
      <div class="panel-title">EXPLAIN · covering index check</div>
      <div class="admin-toolbar">
        <el-select v-model="explainQuery" style="width: 210px">
          <el-option label="Q12 · customer stats" value="q12" />
          <el-option label="Q14 · dish sales" value="q14" />
          <el-option label="Q15a · live JOIN" value="q15a" />
          <el-option label="Q15b · pre-aggregated" value="q15b" />
        </el-select>
        <el-input-number v-if="explainQuery === 'q12'" v-model="explainUserId" :min="1" :max="999999" />
        <el-input-number v-if="explainQuery === 'q14'" v-model="explainDishId" :min="1" :max="999999" />
        <el-button :loading="explainLoading" @click="runExplain">Run EXPLAIN</el-button>
      </div>

      <el-table v-if="plan.length" :data="plan" style="width: 100%">
        <el-table-column prop="id" label="id" width="55" />
        <el-table-column prop="select_type" label="select_type" width="120" />
        <el-table-column prop="table" label="table" width="120" />
        <el-table-column prop="type" label="type" width="100" />
        <el-table-column prop="key" label="key" min-width="200" />
        <el-table-column prop="rows" label="rows" width="80" />
        <el-table-column label="Extra" min-width="240">
          <template #default="{ row }">
            <el-tag v-if="usingIndex(row)" type="success" size="small" style="margin-right: 6px">
              Using index
            </el-tag>
            <span>{{ row.Extra || row.extra }}</span>
          </template>
        </el-table-column>
      </el-table>
      <p class="admin-note" style="margin-top: 8px">
        Q12 uses <code>idx_orders_user_status_amt</code> and Q14 uses
        <code>idx_order_detail_dish_cov</code>; both should show <strong>Using index</strong>.
      </p>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import SalesBarChart from '@/components/SalesBarChart.vue'
import { getDailySales, getDishSales, getExplain, refreshSales } from '@/api/admin'
import { money } from '@/utils/format'

const today = new Date()
const start = new Date(today)
start.setDate(start.getDate() - 29)
const iso = (date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`

const range = ref([iso(start), iso(today)])
const source = ref('live')
const rows = ref([])
const loading = ref(true)
const refreshing = ref(false)

const dishId = ref(1)
const dishSales = ref(null)
const dishLoading = ref(false)

const explainQuery = ref('q12')
const explainUserId = ref(1)
const explainDishId = ref(1)
const explainLoading = ref(false)
const plan = ref([])

const chartHeight = computed(() => Math.min(360, Math.max(220, rows.value.length * 30)))

onMounted(load)

async function load() {
  loading.value = true
  try {
    rows.value = await getDailySales({
      source: source.value,
      from: range.value?.[0],
      to: range.value?.[1]
    })
  } catch {
    rows.value = []
  } finally {
    loading.value = false
  }
}

async function refresh() {
  refreshing.value = true
  try {
    const count = await refreshSales()
    ElMessage.success(`daily_sales_summary refreshed (${count} rows)`)
    if (source.value === 'preagg') {
      await load()
    }
  } catch {
    // Interceptor shows the message.
  } finally {
    refreshing.value = false
  }
}

async function loadDishSales() {
  dishLoading.value = true
  try {
    dishSales.value = await getDishSales(dishId.value)
  } catch {
    dishSales.value = null
  } finally {
    dishLoading.value = false
  }
}

async function runExplain() {
  explainLoading.value = true
  try {
    const data = await getExplain({
      query: explainQuery.value,
      userId: explainQuery.value === 'q12' ? explainUserId.value : undefined,
      dishId: explainQuery.value === 'q14' ? explainDishId.value : undefined,
      from: range.value?.[0],
      to: range.value?.[1]
    })
    plan.value = data.plan || []
  } catch {
    plan.value = []
  } finally {
    explainLoading.value = false
  }
}

function usingIndex(row) {
  return String(row.Extra ?? row.extra ?? '').includes('Using index')
}
</script>

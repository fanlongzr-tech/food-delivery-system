<template>
  <div>
    <div class="console-head">
      <div>
        <h1>Sales &amp; query plans</h1>
        <p class="console-head__sub">Units sold by dish, and the indexes the reports actually use.</p>
      </div>
      <div class="console-head__actions">
        <button type="button" class="btn btn--quiet btn--small" :disabled="loading" @click="load">
          Refresh
        </button>
      </div>
    </div>

    <div class="toolbar">
      <label class="date-field">
        <span class="field-label">From</span>
        <input v-model="from" class="input" type="date" aria-label="From date" @change="load" />
      </label>
      <label class="date-field">
        <span class="field-label">To</span>
        <input v-model="to" class="input" type="date" aria-label="To date" @change="load" />
      </label>

      <div class="segmented" style="margin-left: 6px">
        <button type="button" :aria-pressed="source === 'live'" @click="setSource('live')">
          Live join · Q15a
        </button>
        <button type="button" :aria-pressed="source === 'preagg'" @click="setSource('preagg')">
          Pre-aggregated · Q15b
        </button>
      </div>

      <span class="spacer"></span>
      <button type="button" class="btn btn--quiet btn--small" :disabled="refreshing" @click="refresh">
        {{ refreshing ? 'Rebuilding…' : 'Rebuild summary' }}
      </button>
    </div>

    <p class="block__note" style="margin-bottom: 18px">
      The pre-aggregated rows are a snapshot: complete orders, rebuild, then compare. The live join
      always reflects current completed orders.
    </p>

    <PageSkeleton v-if="loading" variant="table" :count="5" />

    <template v-else>
      <section v-if="rows.length" class="block">
        <div class="block__head">
          <h3>Units sold by dish</h3>
          <span class="micro muted">Top {{ Math.min(rows.length, 10) }} · {{ source === 'live' ? 'live' : 'snapshot' }}</span>
        </div>
        <SalesBarChart :rows="rows" metric="quantity" :height="chartHeight" />
      </section>

      <div class="table-wrap" style="margin-top: 18px">
        <table class="data">
          <thead>
            <tr>
              <th style="width: 120px">Category ID</th>
              <th>Dish</th>
              <th class="num" style="width: 100px">Orders</th>
              <th class="num" style="width: 100px">Units</th>
              <th class="num" style="width: 130px">Revenue</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.dishId">
              <td class="mono muted">{{ row.categoryId }}</td>
              <td><strong>{{ row.dishName }}</strong></td>
              <td class="num">{{ row.totalOrders }}</td>
              <td class="num">{{ row.totalQuantity }}</td>
              <td class="num money">{{ money(row.totalRevenue) }}</td>
            </tr>
            <tr v-if="!rows.length">
              <td colspan="5">
                <p class="console-empty">No completed sales in this range.</p>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <section class="block" style="margin-top: 18px">
        <div class="block__head">
          <h3>Q14 · one dish, lifetime</h3>
          <span class="micro muted">Covering index check</span>
        </div>
        <div class="row" style="flex-wrap: wrap">
          <input
            v-model.number="dishId"
            class="input"
            type="number"
            min="1"
            style="width: 110px"
            aria-label="Dish ID"
          />
          <button type="button" class="btn btn--quiet btn--small" :disabled="dishLoading" @click="loadDishSales">
            {{ dishLoading ? 'Loading…' : 'Load dish sales' }}
          </button>
          <p v-if="dishSales" class="q14-result">
            <strong>{{ dishSales.unitsSold }}</strong> units ·
            <span class="money">{{ money(dishSales.grossRevenue) }}</span>
          </p>
        </div>
      </section>

      <section class="block">
        <div class="block__head">
          <h3>EXPLAIN</h3>
          <span class="micro muted">Q12 · Q14 · Q15</span>
        </div>

        <div class="toolbar" style="margin-bottom: 12px">
          <select v-model="explainQuery" class="select" aria-label="Query">
            <option value="q12">Q12 · customer stats</option>
            <option value="q14">Q14 · dish sales</option>
            <option value="q15a">Q15a · live join</option>
            <option value="q15b">Q15b · pre-aggregated</option>
          </select>
          <input
            v-if="explainQuery === 'q12'"
            v-model.number="explainUserId"
            class="input"
            type="number"
            min="1"
            style="width: 110px"
            aria-label="User ID"
          />
          <input
            v-if="explainQuery === 'q14'"
            v-model.number="explainDishId"
            class="input"
            type="number"
            min="1"
            style="width: 110px"
            aria-label="Dish ID"
          />
          <button type="button" class="btn btn--quiet btn--small" :disabled="explainLoading" @click="runExplain">
            {{ explainLoading ? 'Running…' : 'Run EXPLAIN' }}
          </button>
        </div>

        <div v-if="plan.length" class="table-wrap">
          <table class="data">
            <thead>
              <tr>
                <th style="width: 50px">id</th>
                <th style="width: 130px">select_type</th>
                <th style="width: 130px">table</th>
                <th style="width: 100px">type</th>
                <th>key</th>
                <th class="num" style="width: 80px">rows</th>
                <th style="width: 260px">Extra</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(row, index) in plan" :key="index">
                <td class="mono">{{ row.id }}</td>
                <td class="mono muted">{{ row.select_type }}</td>
                <td class="mono">{{ row.table }}</td>
                <td class="mono">{{ row.type }}</td>
                <td class="mono">{{ row.key }}</td>
                <td class="num">{{ row.rows }}</td>
                <td>
                  <span v-if="usingIndex(row)" class="tag tag--jade" style="margin-right: 6px">
                    Using index
                  </span>
                  <span class="micro muted">{{ row.Extra || row.extra }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-else class="console-empty" style="padding: 24px 0 8px">
          Run a plan to inspect the access path.
        </p>

        <p class="block__note" style="margin-top: 12px">
          Q12 should use <code>idx_orders_user_status_amt</code> and Q14
          <code>idx_order_detail_dish_cov</code>; both show <strong>Using index</strong> when the
          covering index is picked.
        </p>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import SalesBarChart from '@/components/SalesBarChart.vue'
import { getDailySales, getDishSales, getExplain, refreshSales } from '@/api/admin'
import { money } from '@/utils/format'
import { toast } from '@/utils/toast'

const today = new Date()
const start = new Date(today)
start.setDate(start.getDate() - 29)
const iso = (date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`

const from = ref(iso(start))
const to = ref(iso(today))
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

const chartHeight = computed(() => Math.min(340, Math.max(200, rows.value.length * 30)))

onMounted(load)

function setSource(value) {
  source.value = value
  load()
}

async function load() {
  loading.value = true
  try {
    rows.value = await getDailySales({ source: source.value, from: from.value, to: to.value })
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
    toast.success(`Summary rebuilt · ${count} rows`)
    if (source.value === 'preagg') await load()
  } catch {
    /* reported by the request layer */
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
      from: from.value,
      to: to.value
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

<style scoped>
.date-field {
  display: flex;
  align-items: center;
  gap: 7px;
}

.date-field .field-label {
  white-space: nowrap;
}

.date-field .input {
  width: 148px;
  min-width: 0;
}

.q14-result {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-size: 14px;
}

.q14-result strong {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 600;
}
</style>

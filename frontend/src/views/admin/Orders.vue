<template>
  <div>
    <div class="section-title">
      <div>
        <div class="eyebrow">Kitchen board</div>
        <h2>Orders</h2>
      </div>
      <div class="row">
        <span class="admin-note">
          <span :style="{ color: sseState === 'live' ? 'var(--success)' : 'var(--muted)' }">●</span>
          {{ sseState === 'live' ? 'Live updates (SSE)' : 'Connecting…' }}
        </span>
        <el-button text :loading="loading" @click="load">Refresh</el-button>
      </div>
    </div>

    <div class="filter-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        class="filter-tab"
        :class="{ active: active === tab.value }"
        @click="changeTab(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <PageSkeleton v-if="loading && !orders.length" variant="list" :count="4" />

    <template v-else>
      <div v-if="orders.length">
        <div v-if="isMobile" class="stack">
          <article v-for="order in orders" :key="order.id" class="admin-order-card">
            <div class="admin-order-head">
              <div>
                <strong>{{ order.number }}</strong>
                <div class="admin-note">{{ formatTime(order.orderTime) }}</div>
              </div>
              <StatusTag :status="order.status" />
            </div>
            <div class="admin-order-meta">
              <span>{{ order.consignee }}</span>
              <span>{{ order.phone }}</span>
              <span class="price">{{ money(order.amount) }}</span>
            </div>
            <div class="admin-order-actions">
              <el-button
                v-if="order.status === 2"
                size="small"
                type="primary"
                :loading="actingId === order.id"
                @click="accept(order)"
              >
                Accept
              </el-button>
              <el-button
                v-if="order.status === 2"
                size="small"
                :loading="actingId === order.id"
                @click="reject(order)"
              >
                Reject
              </el-button>
              <el-button
                v-if="order.status === 3"
                size="small"
                type="primary"
                :loading="actingId === order.id"
                @click="deliver(order)"
              >
                Out for delivery
              </el-button>
              <el-button
                v-if="order.status === 4"
                size="small"
                type="success"
                :loading="actingId === order.id"
                @click="complete(order)"
              >
                Complete
              </el-button>
              <el-button size="small" text @click="openDetail(order)">Details</el-button>
            </div>
          </article>
        </div>

        <div v-else class="table-card">
          <el-table :data="orders" row-key="id" style="width: 100%">
            <el-table-column prop="number" label="Order" min-width="200" />
            <el-table-column prop="consignee" label="Customer" min-width="130" />
            <el-table-column label="Amount" width="120">
              <template #default="{ row }">
                <span class="price">{{ money(row.amount) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="Placed" width="150">
              <template #default="{ row }">{{ formatTime(row.orderTime) }}</template>
            </el-table-column>
            <el-table-column label="Status" width="140">
              <template #default="{ row }">
                <StatusTag :status="row.status" />
              </template>
            </el-table-column>
            <el-table-column label="Actions" min-width="300" fixed="right">
              <template #default="{ row }">
                <div class="row" style="gap: 6px; flex-wrap: wrap">
                  <el-button
                    v-if="row.status === 2"
                    size="small"
                    type="primary"
                    :loading="actingId === row.id"
                    @click="accept(row)"
                  >
                    Accept
                  </el-button>
                  <el-button
                    v-if="row.status === 2"
                    size="small"
                    :loading="actingId === row.id"
                    @click="reject(row)"
                  >
                    Reject
                  </el-button>
                  <el-button
                    v-if="row.status === 3"
                    size="small"
                    type="primary"
                    :loading="actingId === row.id"
                    @click="deliver(row)"
                  >
                    Deliver
                  </el-button>
                  <el-button
                    v-if="row.status === 4"
                    size="small"
                    type="success"
                    :loading="actingId === row.id"
                    @click="complete(row)"
                  >
                    Complete
                  </el-button>
                  <el-button size="small" text @click="openDetail(row)">Details</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <EmptyState
        v-else
        class="surface"
        title="No orders in this tab"
        description="New paid orders will appear here automatically via the live stream."
      />
    </template>

    <el-drawer
      v-model="drawer.visible"
      title="Order detail"
      :size="isMobile ? '92%' : '440px'"
    >
      <el-skeleton v-if="drawer.loading" :rows="7" animated />

      <template v-else-if="drawer.order">
        <div class="drawer-section">
          <h4>Order</h4>
          <div class="drawer-line">
            <strong>{{ drawer.order.number }}</strong>
            <span class="spacer"></span>
            <StatusTag :status="drawer.order.status" />
          </div>
          <div class="admin-note">Placed {{ formatTime(drawer.order.orderTime) }}</div>
        </div>

        <div class="drawer-section">
          <h4>Customer</h4>
          <div class="drawer-line">{{ drawer.order.consignee }} · {{ drawer.order.phone }}</div>
          <div class="admin-note">{{ drawer.order.address }}</div>
          <div v-if="drawer.order.remark" class="admin-note" style="margin-top: 6px">
            Remark: {{ drawer.order.remark }}
          </div>
        </div>

        <div class="drawer-section">
          <h4>Items</h4>
          <div v-for="item in drawer.order.items" :key="item.id" class="drawer-line">
            <span style="flex: 1">
              {{ item.name }}
              <span class="muted">
                {{ item.dishFlavor ? `· ${item.dishFlavor}` : '' }} × {{ item.number }}
              </span>
            </span>
            <span class="price">{{ money(item.subtotal) }}</span>
          </div>
          <div class="summary-total">
            <span>Total</span>
            <span class="price">{{ money(drawer.order.amount) }}</span>
          </div>
        </div>

        <div class="drawer-actions">
          <el-button
            v-if="drawer.order.status === 2"
            type="primary"
            :loading="actingId === drawer.order.id"
            @click="accept(drawer.order)"
          >
            Accept
          </el-button>
          <el-button
            v-if="drawer.order.status === 2"
            :loading="actingId === drawer.order.id"
            @click="reject(drawer.order)"
          >
            Reject
          </el-button>
          <el-button
            v-if="drawer.order.status === 3"
            type="primary"
            :loading="actingId === drawer.order.id"
            @click="deliver(drawer.order)"
          >
            Out for delivery
          </el-button>
          <el-button
            v-if="drawer.order.status === 4"
            type="success"
            :loading="actingId === drawer.order.id"
            @click="complete(drawer.order)"
          >
            Complete
          </el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import PageSkeleton from '@/components/PageSkeleton.vue'
import StatusTag from '@/components/StatusTag.vue'
import {
  acceptOrder,
  completeOrder,
  deliverOrder,
  getAdminOrder,
  getBoard,
  rejectOrder
} from '@/api/admin'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/auth'
import { formatTime, money } from '@/utils/format'

const { isMobile } = useViewport()
const auth = useAuthStore()

const tabs = [
  { value: 2, label: 'New' },
  { value: 3, label: 'Preparing' },
  { value: 4, label: 'Delivering' },
  { value: 5, label: 'Completed' },
  { value: 6, label: 'Cancelled' },
  { value: 'all', label: 'All' }
]

const active = ref(2)
const orders = ref([])
const loading = ref(false)
const pendingReload = ref(false)
const actingId = ref(null)
const sseState = ref('connecting')
const drawer = reactive({ visible: false, loading: false, order: null })

let source = null

onMounted(() => {
  load()
  connectStream()
})

onUnmounted(() => {
  if (source) source.close()
})

function connectStream() {
  const token = encodeURIComponent(auth.token)
  source = new EventSource(`/api/admin/orders/stream?token=${token}`)
  source.onopen = () => {
    sseState.value = 'live'
  }
  source.onerror = () => {
    sseState.value = 'connecting'
    // EventSource reconnects automatically; keep the source open.
  }
  source.addEventListener('orders-changed', () => {
    load()
  })
}

function changeTab(value) {
  active.value = value
  load()
}

async function load() {
  if (loading.value) {
    pendingReload.value = true
    return
  }
  loading.value = true
  try {
    orders.value = await getBoard({
      status: active.value === 'all' ? undefined : Number(active.value),
      size: 100
    })
  } catch {
    // Interceptor shows the message.
  } finally {
    loading.value = false
    if (pendingReload.value) {
      pendingReload.value = false
      load()
    }
  }
}

async function openDetail(row) {
  drawer.visible = true
  drawer.loading = true
  drawer.order = null
  try {
    drawer.order = await getAdminOrder(row.id)
  } catch {
    drawer.visible = false
  } finally {
    drawer.loading = false
  }
}

async function act(row, action, message) {
  if (actingId.value) return
  actingId.value = row.id
  try {
    await action()
    ElMessage.success(message)
    await load()
    if (drawer.visible) {
      drawer.order = await getAdminOrder(row.id)
    }
  } catch {
    // Interceptor shows the message.
  } finally {
    actingId.value = null
  }
}

function accept(row) {
  act(row, () => acceptOrder(row.id), 'Order accepted')
}

function deliver(row) {
  act(row, () => deliverOrder(row.id), 'Order is out for delivery')
}

function complete(row) {
  act(row, () => completeOrder(row.id), 'Order completed')
}

async function reject(row) {
  let reason
  try {
    const response = await ElMessageBox.prompt('Reason shown to the customer', 'Reject order', {
      inputPattern: /\S+/,
      inputErrorMessage: 'Enter a reason',
      confirmButtonText: 'Reject order',
      cancelButtonText: 'Keep order',
      type: 'warning'
    })
    reason = response.value
  } catch {
    return
  }
  act(row, () => rejectOrder(row.id, reason), 'Order rejected, stock restored and payment refunded')
}
</script>
